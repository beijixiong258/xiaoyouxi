package com.xiaoyouxi.controller;

import com.xiaoyouxi.domain.dto.BuildingDTO;
import com.xiaoyouxi.domain.dto.MemberDTO;
import com.xiaoyouxi.domain.entity.Member;
import com.xiaoyouxi.domain.vo.AccountVO;
import com.xiaoyouxi.game.GameWorld;
import com.xiaoyouxi.service.ICommunityService;
import com.xiaoyouxi.service.IMemberService;
import com.xiaoyouxi.websocket.CommunitySocket;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {
    private final IMemberService members;
    private final ICommunityService community;
    private final CommunitySocket socket;
    private final GameWorld world;

    @GetMapping("/members")
    public List<AccountVO> members() {
        return members.lambdaQuery().orderByAsc(Member::getId).list().stream().map(AccountVO::from).toList();
    }

    @PostMapping("/members")
    public void create(@Valid @RequestBody MemberDTO form) {
        members.provision(null, form);
        socket.changed();
    }

    @PutMapping("/members/{id}")
    public void update(@PathVariable long id, @Valid @RequestBody MemberDTO form) {
        Member before = members.getById(id);
        members.provision(id, form);
        socket.revalidate(id);
        if (before != null && (!before.getRoomId().equals(form.roomId())
                || before.getSlot() != form.slot() || !before.getEnabled().equals(form.enabled())
                || (form.password() != null && !form.password().isEmpty()))) {
            world.relocated(id);
        }
        socket.changed();
    }

    @PutMapping("/building")
    public void rename(@Valid @RequestBody BuildingDTO form) {
        community.rename(form);
        socket.changed();
    }
}
