package com.zkx.fsrsvocab.config.security.jwt;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * JwtUserPrincipal：应用配置组件（config）。
 * <p>
 * 用于集中声明 Bean、跨域/安全/文档等基础能力，便于审计与维护。
 * <p>
 * 源码位置：`src/main/java/com/zkx/fsrsvocab/config/security/jwt/JwtUserPrincipal.java`
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
public class JwtUserPrincipal {

    private Long userId;
    private String email;
    private String nickname;
    private Integer passwordVersion;
}
