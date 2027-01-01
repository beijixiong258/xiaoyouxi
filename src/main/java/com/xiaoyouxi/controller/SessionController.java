package com.xiaoyouxi.controller;

import com.xiaoyouxi.domain.dto.PasswordDTO;
import com.xiaoyouxi.domain.vo.SessionVO;
import com.xiaoyouxi.security.PlayerPrincipal;
import com.xiaoyouxi.service.ICommunityService;
import com.xiaoyouxi.service.IMemberService;
import com.xiaoyouxi.websocket.CommunitySocket;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SessionController {
    private final ICommunityService community;
    private final IMemberService members;
    private final CommunitySocket socket;

    @GetMapping("/session")
    public SessionVO session(@AuthenticationPrincipal PlayerPrincipal player, CsrfToken token) {
        return new SessionVO(player != null, token.getToken(), community.title(),
                player != null && player.isMustChange());
    }

    @PostMapping("/password")
    public void changePassword(@AuthenticationPrincipal PlayerPrincipal player,
                               @Valid @RequestBody PasswordDTO password, HttpServletRequest request) {
        members.changePassword(player.getPlayerId(), password);
        socket.revalidate(player.getPlayerId());
        request.getSession().invalidate();
    }
}
