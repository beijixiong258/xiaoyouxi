package com.xiaoyouxi.controller;

import com.xiaoyouxi.domain.dto.ActionDTO;
import com.xiaoyouxi.domain.vo.WorldVO;
import com.xiaoyouxi.game.GameWorld;
import com.xiaoyouxi.security.PlayerPrincipal;
import com.xiaoyouxi.websocket.CommunitySocket;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class WorldController {
    private final GameWorld world;
    private final CommunitySocket socket;

    @GetMapping("/world")
    public WorldVO world(@AuthenticationPrincipal PlayerPrincipal player) {
        return world.snapshot(player.getPlayerId());
    }

    @PostMapping("/actions")
    public void act(@AuthenticationPrincipal PlayerPrincipal player, @Valid @RequestBody ActionDTO action) {
        world.act(player.getPlayerId(), action);
        socket.changed();
    }
}
