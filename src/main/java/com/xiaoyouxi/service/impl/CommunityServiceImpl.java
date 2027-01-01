package com.xiaoyouxi.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xiaoyouxi.common.GameException;
import com.xiaoyouxi.config.CommunityProperties;
import com.xiaoyouxi.domain.dto.BuildingDTO;
import com.xiaoyouxi.domain.entity.Community;
import com.xiaoyouxi.domain.entity.DormRoom;
import com.xiaoyouxi.domain.entity.Member;
import com.xiaoyouxi.game.RoomLayout;
import com.xiaoyouxi.mapper.CommunityMapper;
import com.xiaoyouxi.mapper.DormRoomMapper;
import com.xiaoyouxi.service.ICommunityService;
import com.xiaoyouxi.service.IMemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CommunityServiceImpl extends ServiceImpl<CommunityMapper, Community> implements ICommunityService {
    private final DormRoomMapper roomMapper;
    private final CommunityProperties properties;
    private final Environment environment;
    private final PasswordEncoder encoder;
    private final IMemberService members;

    @Override
    @Transactional
    public void initialize() {
        if (getById(1L) != null) {
            return;
        }
        String password = environment.getProperty("GAME_ADMIN_PASSWORD", "");
        if (password.isBlank() || password.length() < 8 || password.length() > 64
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("首次启动请设置 GAME_ADMIN_PASSWORD，要求 8~64 个字符且最多 72 字节");
        }
        Community community = new Community();
        community.setId(1L);
        community.setName(properties.name());
        save(community);
        List<String> names = validated(properties.rooms());
        for (int index = 0; index < names.size(); index++) {
            DormRoom room = new DormRoom();
            room.setRoomIndex(index);
            room.setLayoutKey(RoomLayout.DORM_4);
            room.setName(names.get(index));
            roomMapper.insert(room);
        }
        Member owner = new Member();
        owner.setUsername(properties.adminUsername());
        owner.setNickname(properties.adminNickname());
        owner.setRoomId(rooms().get(0).getId());
        owner.setSlot(1);
        owner.setColor("#e5774f");
        owner.setEnabled(true);
        owner.setAdmin(true);
        owner.setPasswordHash(encoder.encode(password));
        owner.setMustChange(false);
        owner.setAuthVersion(1);
        members.save(owner);
    }

    @Override
    @Transactional
    public void rename(BuildingDTO dto) {
        List<String> names = validated(dto.rooms());
        List<DormRoom> existing = rooms();
        if (names.size() != existing.size()) {
            throw new GameException("请为每间寝室指定一个名字");
        }
        lambdaUpdate().eq(Community::getId, 1L).set(Community::getName, dto.name().strip()).update();
        for (DormRoom room : existing) {
            room.setName(names.get(room.getRoomIndex()));
            roomMapper.updateById(room);
        }
    }

    @Override
    public List<DormRoom> rooms() {
        return roomMapper.selectList(Wrappers.lambdaQuery(DormRoom.class).orderByAsc(DormRoom::getRoomIndex));
    }

    @Override
    public String title() {
        return getById(1L).getName();
    }

    private List<String> validated(List<String> input) {
        List<String> names = input.stream().map(String::strip).toList();
        if (names.stream().distinct().count() != names.size()) {
            throw new GameException("寝室名称不能重复");
        }
        return names;
    }
}
