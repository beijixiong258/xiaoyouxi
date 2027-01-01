package com.xiaoyouxi.game;

import com.xiaoyouxi.ai.FloorDigest;
import com.xiaoyouxi.common.GameException;
import com.xiaoyouxi.domain.dto.ActionDTO;
import com.xiaoyouxi.domain.entity.DormRoom;
import com.xiaoyouxi.domain.entity.Member;
import com.xiaoyouxi.domain.vo.ActivityVO;
import com.xiaoyouxi.domain.vo.PlayerVO;
import com.xiaoyouxi.domain.vo.RoomVO;
import com.xiaoyouxi.domain.vo.WorldVO;
import com.xiaoyouxi.game.RoomLayout.Point;
import com.xiaoyouxi.service.IChatService;
import com.xiaoyouxi.service.ICommunityService;
import com.xiaoyouxi.service.IMemberService;
import com.xiaoyouxi.websocket.CommunitySocket;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 一个部署实例只有一个楼层。所有涉及占座、移动的读写在同一个监视器内完成。
 * 数据库保存住户与聊天，位置、临时动作和环境只在内存中保留。
 */
@Component
@RequiredArgsConstructor
public class GameWorld {
    private final IMemberService members;
    private final ICommunityService community;
    private final IChatService chat;
    private final FloorDigest digest;
    private final CommunitySocket socket;
    private final Map<Long, Motion> motions = new HashMap<>();
    private final Map<Long, Long> lastAction = new HashMap<>();
    // 自动入座允许稍后出门活动。用户主动选择的坐下、睡觉或陪伴优先保留。
    private final Set<Long> autoSeated = new HashSet<>();
    private final Map<Long, Long> wavingUntil = new HashMap<>();
    private boolean night;
    private boolean rain;
    private boolean cats;
    private String notice = "";

    // 状态依附于坐姿。走动、串门、睡觉等动作替换 Motion 时自然结束。
    private record Motion(String pose, Point point, Long target, ActivityVO activity) {
        Motion(String pose, Point point, Long target) {
            this(pose, point, target, null);
        }

        Motion withActivity(ActivityVO next) {
            return new Motion(pose, point, target, next);
        }
    }

    private record Floor(List<DormRoom> rooms, Map<Long, Member> roster, Set<Long> online) {
        Member resident(Long id) {
            Member result = roster.get(id);
            if (result == null || !result.getEnabled()) {
                throw new GameException("住户不存在或账号已停用");
            }
            return result;
        }

        Motion home(Member player, boolean bed) {
            DormRoom room = rooms.stream().filter(r -> r.getId().equals(player.getRoomId()))
                    .findFirst().orElseThrow();
            Point point = room.getLayoutKey().furniture(room.getRoomIndex(), player.getSlot(), bed);
            return new Motion(bed ? "SLEEP" : "SIT", point, null);
        }

        Point walkable(Double x, Double z) {
            return rooms.get(0).getLayoutKey().walkable(x, z, rooms.size());
        }
    }

    private Floor current() {
        Map<Long, Member> roster = new LinkedHashMap<>();
        members.lambdaQuery().orderByAsc(Member::getId).list().forEach(m -> roster.put(m.getId(), m));
        var floor = new Floor(community.rooms(), roster, socket.online());
        retainOnline(floor.online());
        for (Long id : floor.online()) {
            var member = roster.get(id);
            if (member != null && member.getEnabled() && !motions.containsKey(id)) {
                seat(floor, member);
                autoSeated.add(id);
                lastAction.put(id, System.currentTimeMillis());
            }
        }
        return floor;
    }

    private void retainOnline(Set<Long> online) {
        motions.keySet().retainAll(online);
        lastAction.keySet().retainAll(online);
        autoSeated.retainAll(online);
        wavingUntil.keySet().retainAll(online);
    }

    public synchronized WorldVO snapshot(long id) {
        Floor floor = current();
        Member me = floor.resident(id);
        List<PlayerVO> players = floor.roster().values().stream().filter(Member::getEnabled)
                .map(p -> player(floor, p)).toList();
        int online = (int) players.stream().filter(PlayerVO::online).count();
        int visitors = (int) players.stream().filter(p -> "VISIT".equals(p.pose())).count();
        return new WorldVO(community.title(), id, me.getAdmin(),
                floor.rooms().stream().map(RoomVO::from).toList(), players, chat.visibleTo(me, floor.roster()),
                night, rain, cats, notice, digest.render(players.size(), online, visitors, night, rain, cats),
                System.currentTimeMillis());
    }

    private PlayerVO player(Floor floor, Member member) {
        long id = member.getId();
        Motion motion = motions.get(id);
        if (motion == null) {
            motion = floor.home(member, true);
        }
        String pose = wavingUntil.containsKey(id) && floor.online().contains(id) ? "WAVE" : motion.pose();
        ActivityVO activity = motion.activity();
        if (activity != null && activity.endsAt() <= System.currentTimeMillis()) {
            activity = null;
        }
        return new PlayerVO(id, member.getNickname(), member.getColor(), member.getRoomId(), member.getSlot(),
                floor.online().contains(id), pose, motion.point().x(), motion.point().z(), motion.target(), activity);
    }

    public synchronized void act(long id, ActionDTO action) {
        Floor floor = current();
        Member me = floor.resident(id);
        if (!floor.online().contains(id)) {
            throw new GameException("正在恢复连接，请稍后再试");
        }
        long now = System.currentTimeMillis();
        switch (action.type()) {
            case "MOVE" -> motions.put(id, new Motion("IDLE", floor.walkable(action.x(), action.z()), null));
            case "SIT" -> seat(floor, me);
            case "ACTIVITY" -> startActivity(floor, me, action, now);
            case "END_ACTIVITY" -> motions.computeIfPresent(id, (key, motion) -> motion.withActivity(null));
            case "SLEEP" -> motions.put(id, floor.home(me, true));
            case "ROAM" -> roam(floor, id);
            case "WAVE" -> wavingUntil.put(id, now + 3500);
            case "VISIT", "TAKE" -> visit(floor, id, action);
            case "CHAT" -> chat.post(me, action, floor.roster());
            case "COLOR" -> members.changeColor(id, action.color());
            case "NIGHT", "RAIN", "CATS", "NOTICE" -> manage(me, action);
            default -> throw new GameException("没有这个动作");
        }
        switch (action.type()) {
            case "SIT", "ACTIVITY", "SLEEP", "ROAM", "VISIT", "TAKE", "MOVE" -> autoSeated.remove(id);
        }
        if (!"WAVE".equals(action.type())) {
            wavingUntil.remove(id);
        }
        lastAction.put(id, now);
    }

    private void startActivity(Floor floor, Member me, ActionDTO action, long now) {
        Motion current = motions.get(me.getId());
        if (current == null || !"SIT".equals(current.pose())
                || !current.point().equals(floor.home(me, false).point())) {
            throw new GameException("请先在自己的工位坐下");
        }
        if (!"WORK".equals(action.kind()) && !"LEISURE".equals(action.kind())) {
            throw new GameException("请选择工作或休闲");
        }
        String raw = Objects.toString(action.text(), "");
        String text = raw.strip();
        if (text.isBlank() || text.codePointCount(0, text.length()) > 30
                || raw.codePoints().anyMatch(c -> Character.isISOControl(c) || c == 0x2028 || c == 0x2029)) {
            throw new GameException("请输入 1 到 30 个字，不能换行");
        }
        Integer minutes = action.minutes();
        if (minutes == null || minutes < 1 || minutes > 480) {
            throw new GameException("时长应为 1 到 480 分钟的整数");
        }
        ActivityVO activity = new ActivityVO(action.kind(), text, now + minutes * 60_000L);
        motions.put(me.getId(), current.withActivity(activity));
    }

    private void seat(Floor floor, Member owner) {
        // 主人回座时将借坐者挪到旁边，任意时刻工位只有一位使用者。
        motions.replaceAll((id, motion) -> isTaking(motion, owner.getId())
                ? new Motion("IDLE", beside(floor, motion.point()), null) : motion);
        Motion previous = motions.get(owner.getId());
        Motion seat = floor.home(owner, false);
        if (previous == null || !"SIT".equals(previous.pose()) || !seat.point().equals(previous.point())) {
            motions.put(owner.getId(), seat);
        }
    }

    private static boolean isTaking(Motion motion, long targetId) {
        return "TAKE".equals(motion.pose()) && Objects.equals(motion.target(), targetId);
    }

    private Point beside(Floor floor, Point target) {
        double dx = target.x() % 12 < 6 ? 1.45 : -1.45;
        return floor.walkable(target.x() + dx, target.z());
    }

    private void visit(Floor floor, long visitor, ActionDTO action) {
        Member owner = floor.resident(action.targetId());
        long targetId = owner.getId();
        if (visitor == targetId) {
            throw new GameException("请选择另一位朋友");
        }
        Motion target = motions.getOrDefault(targetId, floor.home(owner, true));
        if ("TAKE".equals(action.type())) {
            if ("SIT".equals(target.pose()) || motions.values().stream().anyMatch(m -> isTaking(m, targetId))) {
                throw new GameException("这张椅子已经有人坐啦");
            }
            motions.put(visitor, new Motion("TAKE", floor.home(owner, false).point(), targetId));
        } else {
            motions.put(visitor, new Motion("VISIT", beside(floor, target.point()), targetId));
        }
    }

    private void manage(Member me, ActionDTO action) {
        if (!me.getAdmin()) {
            throw new AccessDeniedException("仅限管理员");
        }
        switch (action.type()) {
            case "NIGHT" -> night = !night;
            case "RAIN" -> rain = !rain;
            case "CATS" -> cats = !cats;
            case "NOTICE" -> {
                String text = Objects.toString(action.text(), "").strip();
                if (text.length() > 80) {
                    throw new GameException("广播最多 80 字");
                }
                notice = text;
            }
            default -> throw new GameException("未知场景指令");
        }
    }

    public synchronized void relocated(long id) {
        motions.entrySet().removeIf(e -> e.getKey() == id || Objects.equals(e.getValue().target(), id));
        wavingUntil.remove(id);
    }

    private void roam(Floor floor, long id) {
        var random = ThreadLocalRandom.current();
        int room = random.nextInt(floor.rooms().size());
        Point dest = floor.walkable(room * 12 + random.nextDouble(4.5, 7.5), random.nextDouble(2, 11));
        motions.put(id, new Motion("ROAM", dest, null));
    }

    @Scheduled(fixedDelay = 1000L)
    public void tick() {
        if (advance()) {
            socket.changed();
        }
    }

    private synchronized boolean advance() {
        long now = System.currentTimeMillis();
        boolean changed = wavingUntil.values().removeIf(until -> until <= now);
        // 一个账号可能开着多个标签页，最后一条连接断开后才移除其状态。
        retainOnline(socket.online());
        if (motions.isEmpty()) {
            return false;
        }
        Floor floor = null;
        for (long id : List.copyOf(motions.keySet())) {
            Motion motion = motions.get(id);
            if (motion == null) {
                continue;
            }
            if (motion.activity() != null && motion.activity().endsAt() <= now) {
                motions.put(id, motion.withActivity(null));
                changed = true;
            }
            long idle = now - lastAction.getOrDefault(id, now);
            if (("ROAM".equals(motion.pose()) && idle >= 22_000)
                    || (("IDLE".equals(motion.pose()) || autoSeated.contains(id)) && idle >= 120_000)) {
                if (floor == null) {
                    floor = current();
                }
                if (floor.online().contains(id)) {
                    autoSeated.remove(id);
                    roam(floor, id);
                    lastAction.put(id, now);
                    changed = true;
                }
            }
        }
        return changed;
    }
}
