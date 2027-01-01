package com.xiaoyouxi.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xiaoyouxi.common.GameException;
import com.xiaoyouxi.domain.dto.MemberDTO;
import com.xiaoyouxi.domain.dto.PasswordDTO;
import com.xiaoyouxi.domain.entity.DormRoom;
import com.xiaoyouxi.domain.entity.Member;
import com.xiaoyouxi.mapper.DormRoomMapper;
import com.xiaoyouxi.mapper.ChatMessageMapper;
import com.xiaoyouxi.mapper.MemberMapper;
import com.xiaoyouxi.service.IMemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class MemberServiceImpl extends ServiceImpl<MemberMapper, Member> implements IMemberService {
    private final PasswordEncoder encoder;
    private final ChatMessageMapper messages;
    private final DormRoomMapper rooms;
    private static final String[] COLORS = {
            "#e5774f", "#67a599", "#9181cb", "#dfa338", "#6295c8", "#d47391" };

    @Override
    public Member findByUsername(String username) {
        return lambdaQuery().eq(Member::getUsername, username).one();
    }

    @Override
    @Transactional
    public void provision(Long id, MemberDTO dto) {
        boolean create = id == null;
        Member member = create ? new Member() : getById(id);
        if (member == null) {
            throw new GameException("账号不存在");
        }
        if (!create && member.getAdmin() && !dto.enabled()) {
            throw new GameException("不能禁用管理员");
        }

        DormRoom room = rooms.selectById(dto.roomId());
        if (room == null || dto.slot() > room.getLayoutKey().capacity()) {
            throw new GameException("房间或床位不存在");
        }
        if (lambdaQuery().eq(Member::getUsername, dto.username())
                .ne(!create, Member::getId, id).exists()) {
            throw new GameException("用户名已使用");
        }
        if (lambdaQuery().eq(Member::getRoomId, dto.roomId()).eq(Member::getSlot, dto.slot())
                .ne(!create, Member::getId, id).exists()) {
            throw new GameException("该床位已经有主人了");
        }

        boolean reset = dto.password() != null && !dto.password().isEmpty();
        if (create || reset) {
            if (!create && member.getAdmin()) {
                throw new GameException("楼长请在个人设置中修改密码");
            }
            member.setPasswordHash(hash(dto.password()));
            member.setMustChange(true);
        }
        if (create) {
            member.setAdmin(false);
            member.setColor(COLORS[(room.getRoomIndex() * room.getLayoutKey().capacity()
                    + dto.slot() - 1) % COLORS.length]);
            member.setAuthVersion(1);
        } else if (!Objects.equals(dto.username(), member.getUsername())) {
            throw new GameException("不能修改登录名，可以修改昵称");
        } else if (reset || !dto.enabled().equals(member.getEnabled())) {
            member.setAuthVersion(member.getAuthVersion() + 1);
        }

        member.setUsername(dto.username());
        member.setNickname(dto.nickname().strip());
        if (create || !Objects.equals(dto.roomId(), member.getRoomId())) {
            // 仅能阅读本次入住之后的室友消息，调换同一寝室的床位不影响历史。
            member.setRoomMessageFloor(messages.latestId());
        }
        member.setRoomId(dto.roomId());
        member.setSlot(dto.slot());
        member.setEnabled(dto.enabled());
        if (create) {
            save(member);
        } else {
            updateById(member);
        }
    }

    @Override
    @Transactional
    public void changePassword(long id, PasswordDTO dto) {
        Member member = getById(id);
        if (!encoder.matches(dto.oldPassword(), member.getPasswordHash())) {
            throw new GameException("原密码不正确");
        }
        if (dto.oldPassword().equals(dto.password())) {
            throw new GameException("新密码不能与原密码相同");
        }
        member.setPasswordHash(hash(dto.password()));
        member.setAuthVersion(member.getAuthVersion() + 1);
        member.setMustChange(false);
        updateById(member);
    }

    @Override
    public void changeColor(long id, String color) {
        if (color == null || !color.matches("#[0-9a-fA-F]{6}")) {
            throw new GameException("请选择有效的颜色");
        }
        lambdaUpdate().eq(Member::getId, id).set(Member::getColor, color).update();
    }

    private String hash(String password) {
        if (password == null || password.isBlank() || password.length() < 8 ||
                password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new GameException("密码至少 8 个字符，最多 72 字节");
        }
        return encoder.encode(password);
    }
}
