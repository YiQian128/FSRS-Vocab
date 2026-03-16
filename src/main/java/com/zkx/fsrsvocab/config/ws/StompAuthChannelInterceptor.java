package com.zkx.fsrsvocab.config.ws;

import com.zkx.fsrsvocab.config.security.jwt.JwtTokenProvider;
import com.zkx.fsrsvocab.config.security.jwt.JwtUserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.security.Principal;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    private static final String ATTR_PRINCIPAL = "ws_principal";

    private final JwtTokenProvider jwtTokenProvider;

    @Override
    public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);
        StompCommand command = accessor.getCommand();
        if (command == null) {
            return message;
        }

        if (command == StompCommand.CONNECT) {
            boolean hasAuthHeader = StringUtils.hasText(accessor.getFirstNativeHeader(HttpHeaders.AUTHORIZATION));
            boolean hasTokenHeader = StringUtils.hasText(accessor.getFirstNativeHeader("token"));
            boolean hasQueryToken = false;
            Map<String, Object> attrs = accessor.getSessionAttributes();
            if (attrs != null) {
                Object q = attrs.get(WsHandshakeInterceptor.ATTR_TOKEN);
                hasQueryToken = q instanceof String s && StringUtils.hasText(s);
            }

            String token = resolveToken(accessor);
            if (!StringUtils.hasText(token)) {
                log.warn("WS CONNECT missing token: sessionId={}, authHeader={}, tokenHeader={}, queryToken={}",
                        accessor.getSessionId(), hasAuthHeader, hasTokenHeader, hasQueryToken);
                throw new IllegalArgumentException("WS_UNAUTHORIZED: missing token");
            }

            Optional<JwtUserPrincipal> jwtPrincipalOpt = jwtTokenProvider.parse(token);
            if (jwtPrincipalOpt.isEmpty()) {
                log.warn("WS CONNECT invalid token: sessionId={}, authHeader={}, tokenHeader={}, queryToken={}, tokenLen={}",
                        accessor.getSessionId(), hasAuthHeader, hasTokenHeader, hasQueryToken, token.length());
                throw new IllegalArgumentException("WS_UNAUTHORIZED: invalid token");
            }

            JwtUserPrincipal jwtPrincipal = jwtPrincipalOpt.get();
            Principal wsPrincipal = new WsUserPrincipal(jwtPrincipal.getUserId(), jwtPrincipal.getEmail(),
                    jwtPrincipal.getNickname());
            accessor.setUser(wsPrincipal);
            storePrincipal(accessor, wsPrincipal);
            accessor.setLeaveMutable(true);
            return MessageBuilder.createMessage(message.getPayload(), accessor.getMessageHeaders());
        }

        boolean principalRestored = restorePrincipal(accessor);
        if (command != StompCommand.CONNECT) {
            String destination = accessor.getDestination();
            Principal user = accessor.getUser();
            String userName = user != null ? user.getName() : "null";
            if (command == StompCommand.SEND && "/app/command".equals(destination)) {
                String contentType = accessor.getFirstNativeHeader("content-type");
                Map<String, Object> attrs = accessor.getSessionAttributes();
                boolean hasAttrs = attrs != null;
                boolean hasPrincipal = attrs != null && attrs.containsKey(ATTR_PRINCIPAL);
                log.info("WS FRAME: cmd={}, sessionId={}, user={}, dest={}, contentType={}, sessionAttrs={}, principalAttr={}",
                        command, accessor.getSessionId(), userName, destination, contentType, hasAttrs, hasPrincipal);
            } else {
                log.info("WS FRAME: cmd={}, sessionId={}, user={}, dest={}", command, accessor.getSessionId(), userName,
                        destination);
            }
        }

        if (accessor.getUser() == null) {
            if (command == StompCommand.DISCONNECT) {
                return message;
            }
            log.warn("WS UNAUTHORIZED: cmd={}, sessionId={}, dest={}", command, accessor.getSessionId(),
                    accessor.getDestination());
            throw new IllegalArgumentException("WS_UNAUTHORIZED: unauthenticated session");
        }

        if (principalRestored) {
            accessor.setLeaveMutable(true);
            return MessageBuilder.createMessage(message.getPayload(), accessor.getMessageHeaders());
        }
        return message;
    }

    private String resolveToken(StompHeaderAccessor accessor) {
        String auth = accessor.getFirstNativeHeader(HttpHeaders.AUTHORIZATION);
        if (auth != null && auth.startsWith("Bearer ")) {
            String bearerToken = auth.substring(7);
            if (StringUtils.hasText(bearerToken)) {
                return bearerToken;
            }
        }

        String token = accessor.getFirstNativeHeader("token");
        if (StringUtils.hasText(token)) {
            return token;
        }

        Map<String, Object> attrs = accessor.getSessionAttributes();
        if (attrs != null) {
            Object q = attrs.get(WsHandshakeInterceptor.ATTR_TOKEN);
            if (q instanceof String s && StringUtils.hasText(s)) {
                return s;
            }
        }
        return null;
    }

    private void storePrincipal(StompHeaderAccessor accessor, Principal principal) {
        Map<String, Object> attrs = accessor.getSessionAttributes();
        if (attrs == null) {
            attrs = new ConcurrentHashMap<>();
            accessor.setSessionAttributes(attrs);
        }
        if (principal == null) {
            return;
        }
        attrs.put(ATTR_PRINCIPAL, principal);
        attrs.put(SimpMessageHeaderAccessor.USER_HEADER, principal);
    }

    private boolean restorePrincipal(StompHeaderAccessor accessor) {
        if (accessor.getUser() != null) {
            return false;
        }
        Map<String, Object> attrs = accessor.getSessionAttributes();
        Principal principal = extractPrincipal(attrs);
        if (principal == null) {
            return false;
        }
        accessor.setUser(principal);
        storePrincipal(accessor, principal);
        return true;
    }

    private Principal extractPrincipal(Map<String, Object> attrs) {
        if (attrs == null) {
            return null;
        }
        Object stored = attrs.get(ATTR_PRINCIPAL);
        if (stored == null) {
            stored = attrs.get(SimpMessageHeaderAccessor.USER_HEADER);
        }
        if (stored instanceof Principal principal) {
            return principal;
        }
        return null;
    }
}
