package com.zkx.fsrsvocab.modules.auth.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * TokenBlacklistService: 管理 JWT 黑名单（基于 Redis）
 * <p>
 * 用于处理登出逻辑：将手动登出的 Token JTI 加入黑名单，直到其自然过期。
 * <p>
 * Redis 不可用时：isBlacklisted 视为「未在黑名单」放行请求；addToBlacklist 仅打日志不抛错，便于开发环境未启 Redis 时仍可登录与调接口。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TokenBlacklistService {

    private final StringRedisTemplate redisTemplate;

    private static final String BLACKLIST_PREFIX = "auth:blacklist:";

    /**
     * 将 Token 加入黑名单
     *
     * @param jti        Token ID
     * @param expiration 过期时间（毫秒时间戳）
     */
    public void addToBlacklist(String jti, long expiration) {
        if (jti == null) {
            return;
        }
        long now = System.currentTimeMillis();
        long ttl = expiration - now;
        if (ttl <= 0) {
            return;
        }
        try {
            String key = BLACKLIST_PREFIX + jti;
            redisTemplate.opsForValue().set(key, "1", ttl, TimeUnit.MILLISECONDS);
            log.info("Token blacklisted: jti={}, ttl={}ms", jti, ttl);
        } catch (RedisConnectionFailureException e) {
            log.warn("Redis unavailable, skip blacklisting jti={}: {}", jti, e.getMessage());
        }
    }

    /**
     * 检查 Token 是否在黑名单中
     *
     * @param jti Token ID
     * @return 若在黑名单中为 true；Redis 不可用时返回 false（放行请求）
     */
    public boolean isBlacklisted(String jti) {
        if (jti == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_PREFIX + jti));
        } catch (RedisConnectionFailureException e) {
            log.warn("Redis unavailable, treat as not blacklisted: {}", e.getMessage());
            return false;
        }
    }
}
