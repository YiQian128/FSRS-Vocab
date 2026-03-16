package com.zkx.fsrsvocab.config.security.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Set;
import java.util.Date;
import java.util.Optional;

/**
 * JWT令牌提供者
 * <p>
 * 负责JWT令牌的生成、解析和验证:
 * <ul>
 * <li>使用HS256算法签名JWT令牌</li>
 * <li>在令牌中存储用户ID、邮箱和昵称</li>
 * <li>验证令牌签名和有效期</li>
 * <li>提供令牌TTL信息供前端使用</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class JwtTokenProvider {

    private final JwtProperties properties;

    private SecretKey key;

    /**
     * 初始化JWT密钥
     * <p>
     * 在Bean创建后执行,验证JWT密钥配置的有效性:
     * <ul>
     * <li>检查密钥是否已配置</li>
     * <li>防止使用占位符作为密钥</li>
     * <li>确保密钥长度满足HS256算法要求(至少32字节)</li>
     * </ul>
     *
     * @throws IllegalStateException 当密钥未配置、为占位符或长度不足时
     */
    @PostConstruct
    public void init() {
        String secret = properties.getSecret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "JWT secret 未配置：请通过配置项 app.jwt.secret 或环境变量 APP_JWT_SECRET 提供（建议 >= 32 字符）");
        }

        // 防止使用常见的占位符值
        String normalized = secret.trim();
        Set<String> placeholders = Set.of(
                "PLEASE_CHANGE_ME_AT_LEAST_32_CHARS_LONG",
                "PLEASE_CHANGE_ME",
                "CHANGE_ME",
                "CHANGEME",
                "changeme");
        if (placeholders.contains(normalized)) {
            throw new IllegalStateException("JWT secret 仍为占位串：请显式配置 app.jwt.secret / APP_JWT_SECRET（建议 >= 32 字符）");
        }

        byte[] secretBytes = normalized.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < 32) {
            throw new IllegalStateException("JWT secret 过短（HS256 建议 >= 32 字节）：请设置 app.jwt.secret / APP_JWT_SECRET");
        }
        this.key = Keys.hmacShaKeyFor(secretBytes);
    }

    /**
     * 生成访问令牌
     * <p>
     * 创建包含用户信息的JWT令牌,设置签发者、主题、有效期等标准声明,
     * 并在自定义声明中存储邮箱、昵称和密码版本号
     *
     * @param principal 用户主体信息
     * @return JWT令牌字符串
     */
    public String generateAccessToken(JwtUserPrincipal principal) {
        Instant now = Instant.now();
        Instant exp = now.plus(properties.getAccessTokenTtl());
        String jti = java.util.UUID.randomUUID().toString();

        return Jwts.builder()
                .issuer(properties.getIssuer())
                .subject(String.valueOf(principal.getUserId()))
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .id(jti) // Inject JTI
                .claim("email", principal.getEmail())
                .claim("nickname", principal.getNickname())
                .claim("passwordVersion", principal.getPasswordVersion())
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * 解析JWT令牌
     * <p>
     * 验证令牌签名和有效期,提取用户信息。
     * 如果令牌无效、过期或签名错误,返回空Optional
     *
     * @param token JWT令牌字符串
     * @return 包含用户信息的Optional,解析失败时为空
     */
    public Optional<JwtUserPrincipal> parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            Long userId = Long.valueOf(claims.getSubject());
            String email = claims.get("email", String.class);
            String nickname = claims.get("nickname", String.class);
            Integer passwordVersion = claims.get("passwordVersion", Integer.class);

            return Optional.of(new JwtUserPrincipal(userId, email, nickname, passwordVersion));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public String getJti(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return claims.getId();
        } catch (Exception e) {
            return null;
        }
    }

    public long getExpiration(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return claims.getExpiration().getTime();
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * 获取访问令牌的有效期(秒)
     * <p>
     * 供前端使用,用于令牌刷新策略
     *
     * @return 令牌有效期(秒)
     */
    public long accessTokenTtlSeconds() {
        return properties.getAccessTokenTtl().toSeconds();
    }
}
