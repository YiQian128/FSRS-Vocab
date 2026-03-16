package com.zkx.fsrsvocab.config.security.jwt;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
/**
 * JwtProperties：应用配置组件（config）。
 * <p>
 * 用于集中声明 Bean、跨域/安全/文档等基础能力，便于审计与维护。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/config/security/jwt/JwtProperties.java`
 */


@Data
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {


    private String issuer = "fsrs-vocab";


    /**
     * HMAC secret for signing JWT access tokens.
     * <p>
     * Must be explicitly configured (recommended >= 32 chars for HS256).
     */
    private String secret;


    private Duration accessTokenTtl = Duration.ofDays(7);
}
