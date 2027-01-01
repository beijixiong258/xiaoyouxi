package com.xiaoyouxi.websocket;

import com.xiaoyouxi.security.PlayerPrincipal;
import com.xiaoyouxi.service.IMemberService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.session.HttpSessionDestroyedEvent;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.socket.server.support.HttpSessionHandshakeInterceptor;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

/** 只向浏览器推送更新信号。实际世界快照在 HTTP 端按当前玩家的权限生成。 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CommunitySocket extends TextWebSocketHandler {
    private static final long TIMEOUT = 85_000L;
    private final ConcurrentMap<String, Connection> clients = new ConcurrentHashMap<>();
    private final IMemberService members;

    private static class Connection {
        final WebSocketSession socket;
        final PlayerPrincipal player;
        final String sessionId;
        volatile long pong = System.currentTimeMillis();

        Connection(WebSocketSession socket, PlayerPrincipal player) {
            this.socket = socket;
            this.player = player;
            this.sessionId = (String) socket.getAttributes()
                    .get(HttpSessionHandshakeInterceptor.HTTP_SESSION_ID_ATTR_NAME);
        }

        synchronized void send(WebSocketMessage<?> message) {
            if (!socket.isOpen()) {
                return;
            }
            try {
                socket.sendMessage(message);
            } catch (IOException | IllegalStateException e) {
                close();
            }
        }

        synchronized void close() {
            try {
                socket.close();
            } catch (IOException e) {
                log.debug("连接已经关闭", e);
            }
        }
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws IOException {
        if (!(session.getPrincipal() instanceof Authentication auth)
                || !(auth.getPrincipal() instanceof PlayerPrincipal player)
                || player.isMustChange() || !player.validFor(members.getById(player.getPlayerId()))) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }
        clients.put(session.getId(), new Connection(session, player));
        changed();
    }

    @Override
    protected void handlePongMessage(WebSocketSession session, PongMessage message) {
        var client = clients.get(session.getId());
        if (client != null) {
            client.pong = System.currentTimeMillis();
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        if (clients.remove(session.getId()) != null) {
            changed();
        }
    }

    public Set<Long> online() {
        return clients.values().stream().filter(c -> c.socket.isOpen())
                .map(c -> c.player.getPlayerId()).collect(Collectors.toSet());
    }

    public void changed() {
        clients.values().forEach(client -> client.send(new TextMessage("update")));
    }

    @Scheduled(fixedDelay = 25_000L)
    public void heartbeat() {
        long now = System.currentTimeMillis();
        for (var client : clients.values()) {
            if (now - client.pong > TIMEOUT) {
                client.close();
            } else {
                client.send(new PingMessage());
            }
        }
    }

    public void revalidate(long playerId) {
        var current = members.getById(playerId);
        clients.values().stream()
                .filter(c -> c.player.getPlayerId() == playerId && !c.player.validFor(current))
                .forEach(Connection::close);
    }

    @EventListener
    public void sessionEnded(HttpSessionDestroyedEvent event) {
        clients.values().stream().filter(c -> event.getId().equals(c.sessionId)).forEach(Connection::close);
    }
}
