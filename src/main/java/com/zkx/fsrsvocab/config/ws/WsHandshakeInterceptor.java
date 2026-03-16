package com.zkx.fsrsvocab.config.ws;

import com.zkx.fsrsvocab.config.AppProperties;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * Batch 1：从 HTTP 握手 query 中捕获 token，作为备用鉴权路径。
 *
 * 主鉴权路径：STOMP CONNECT 头 Authorization: Bearer &lt;token&gt;。
 * 备用路径：/ws?token=&lt;token&gt;（适用于无法设置 CONNECT 头的客户端）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WsHandshakeInterceptor implements HandshakeInterceptor {

    public static final String ATTR_TOKEN = "ws_token";
    private final AppProperties appProperties;

    @Override
    public boolean beforeHandshake(
            @NonNull ServerHttpRequest request,
            @NonNull ServerHttpResponse response,
            @NonNull WebSocketHandler wsHandler,
            @NonNull Map<String, Object> attributes) {
        if (appProperties.getWs().isAllowQueryToken() && request instanceof ServletServerHttpRequest servletReq) {
            HttpServletRequest raw = servletReq.getServletRequest();
            String token = raw.getParameter("token");
            if (StringUtils.hasText(token)) {
                attributes.put(ATTR_TOKEN, token);
            }
        }
        return true;
    }

    @Override
    public void afterHandshake(
            @NonNull ServerHttpRequest request,
            @NonNull ServerHttpResponse response,
            @NonNull WebSocketHandler wsHandler,
            @org.springframework.lang.Nullable Exception exception) {
        // no-op
    }
}
