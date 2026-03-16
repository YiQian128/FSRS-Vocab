package com.zkx.fsrsvocab.config.ws;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.messaging.SessionConnectEvent;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;

/**
 * WS 会话日志：用于定位连接/断开问题（仅日志，不影响功能）。
 */
@Slf4j
@Component
public class WsSessionLogger {

    @EventListener
    public void onSessionConnect(SessionConnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        log.info("WS CONNECT: sessionId={}, user={}", accessor.getSessionId(), userName(accessor));
    }

    @EventListener
    public void onSessionConnected(SessionConnectedEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        log.info("WS CONNECTED: sessionId={}, user={}", accessor.getSessionId(), userName(accessor));
    }

    @EventListener
    public void onSessionSubscribe(SessionSubscribeEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        log.info("WS SUBSCRIBE: sessionId={}, user={}, dest={}", accessor.getSessionId(), userName(accessor),
                accessor.getDestination());
    }

    @EventListener
    public void onSessionDisconnect(SessionDisconnectEvent event) {
        CloseStatus status = event.getCloseStatus();
        String reason = status != null ? status.getReason() : "";
        int code = status != null ? status.getCode() : -1;
        var user = event.getUser();
        String userName = user != null ? user.getName() : "null";
        log.info("WS DISCONNECT: sessionId={}, user={}, code={}, reason={}", event.getSessionId(), userName, code,
                reason);
    }

    private String userName(StompHeaderAccessor accessor) {
        var user = accessor.getUser();
        return user != null ? user.getName() : "null";
    }
}
