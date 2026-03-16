package com.zkx.fsrsvocab.config.ws;

import lombok.Getter;
import lombok.ToString;

import java.security.Principal;

@Getter
@ToString
public class WsUserPrincipal implements Principal {

    private final Long userId;
    private final String email;
    private final String nickname;

    public WsUserPrincipal(Long userId, String email, String nickname) {
        this.userId = userId;
        this.email = email;
        this.nickname = nickname;
    }

    @Override
    public String getName() {
        if (userId == null) {
            throw new IllegalStateException("Authenticated WebSocket principal requires userId");
        }
        return String.valueOf(userId);
    }
}
