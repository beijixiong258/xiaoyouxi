package com.xiaoyouxi.config;

import com.xiaoyouxi.websocket.CommunitySocket;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.support.HttpSessionHandshakeInterceptor;

import java.util.List;

@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketConfigurer {
    private final CommunitySocket socket;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        var sessionId = new HttpSessionHandshakeInterceptor(List.of());
        sessionId.setCreateSession(false);
        registry.addHandler(socket, "/ws").addInterceptors(sessionId);
    }
}
