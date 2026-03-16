package com.zkx.fsrsvocab.modules.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.entity.SysEmailCode;
import com.zkx.fsrsvocab.modules.auth.entity.SysUser;
import com.zkx.fsrsvocab.modules.auth.enums.EmailCodePurpose;
import com.zkx.fsrsvocab.modules.auth.mapper.SysEmailCodeMapper;
import com.zkx.fsrsvocab.modules.auth.mapper.SysUserMapper;
import com.zkx.fsrsvocab.modules.auth.service.EmailCodeService;
import com.zkx.fsrsvocab.modules.auth.service.EmailSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * EmailCodeServiceImpl：邮箱验证码服务（M1）。
 * <p>
 * 设计要点：
 * <ul>
 *   <li>验证码与用途（EmailCodePurpose）绑定，避免"注册码用于重置密码"等串用风险。</li>
 *   <li>verifyAndConsume：验证成功后立即消费（失效），保证一次性使用。</li>
 *   <li>与数据库表 sys_email_code 对应；清理/过期策略由查询条件控制。</li>
 * </ul>
 * <p>
 * 安全说明：
 * <ul>
 *   <li>不记录验证码明文，避免泄露一次性凭证</li>
 *   <li>发送失败会回滚插入记录并返回业务错误码</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailCodeServiceImpl implements EmailCodeService {

    private final SysEmailCodeMapper emailCodeMapper;
    private final SysUserMapper userMapper;
    private final EmailSender emailSender;

    private static final SecureRandom RANDOM = new SecureRandom();

    private static final int EXPIRE_MINUTES = 10;

    private static final int MIN_INTERVAL_SECONDS = 60;

    private static final int MAX_HOURLY_ATTEMPTS_PER_EMAIL = 5;

    private static final int MAX_HOURLY_ATTEMPTS_PER_IP = 10;

    @Override
    public void sendCode(String email, EmailCodePurpose purpose, String requestIp, String requestUa) {

        LocalDateTime nowUtc = LocalDateTime.ofInstant(Instant.now(), ZoneOffset.UTC);
        validateBusinessTarget(email, purpose);

        // 频率限制1：同一邮箱1分钟内只能发1次
        SysEmailCode last = emailCodeMapper.selectOne(new LambdaQueryWrapper<SysEmailCode>()
                .eq(SysEmailCode::getEmail, email)
                .eq(SysEmailCode::getPurpose, purpose.name())
                .orderByDesc(SysEmailCode::getCreatedAt)
                .last("LIMIT 1"));

        if (last != null && last.getCreatedAt() != null) {
            LocalDateTime cutoff = nowUtc.minusSeconds(MIN_INTERVAL_SECONDS);
            if (last.getCreatedAt().isAfter(cutoff)) {
                throw BizException.of(ErrorCode.EMAIL_CODE_RATE_LIMIT);
            }
        }

        // 频率限制2：同一邮箱1小时内最多发5次
        LocalDateTime oneHourAgo = nowUtc.minusHours(1);
        Long emailCount = emailCodeMapper.selectCount(new LambdaQueryWrapper<SysEmailCode>()
                .eq(SysEmailCode::getEmail, email)
                .eq(SysEmailCode::getPurpose, purpose.name())
                .ge(SysEmailCode::getCreatedAt, oneHourAgo));

        if (emailCount != null && emailCount >= MAX_HOURLY_ATTEMPTS_PER_EMAIL) {
            throw BizException.of(ErrorCode.EMAIL_CODE_RATE_LIMIT,
                    "同一邮箱1小时内最多发送" + MAX_HOURLY_ATTEMPTS_PER_EMAIL + "次验证码");
        }

        // 频率限制3：同一IP 1小时内最多发10次（防止批量攻击）
        if (requestIp != null && !requestIp.isBlank()) {
            Long ipCount = emailCodeMapper.selectCount(new LambdaQueryWrapper<SysEmailCode>()
                    .eq(SysEmailCode::getRequestIp, requestIp)
                    .ge(SysEmailCode::getCreatedAt, oneHourAgo));

            if (ipCount != null && ipCount >= MAX_HOURLY_ATTEMPTS_PER_IP) {
                throw BizException.of(ErrorCode.EMAIL_CODE_RATE_LIMIT,
                        "同一IP 1小时内最多发送" + MAX_HOURLY_ATTEMPTS_PER_IP + "次验证码");
            }
        }

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        String salt = randomSalt(16);
        String hash = sha256Hex(code + ":" + salt);

        SysEmailCode record = new SysEmailCode();
        record.setEmail(email);
        record.setPurpose(purpose.name());
        record.setCodeHash(hash);
        record.setSalt(salt);
        record.setExpiresAt(nowUtc.plusMinutes(EXPIRE_MINUTES));
        record.setUsedAt(null);
        record.setRequestIp(requestIp);
        record.setRequestUa(requestUa);
        record.setCreatedAt(nowUtc);

        emailCodeMapper.insert(record);

        try {
            emailSender.sendVerificationCode(email, code, purpose, EXPIRE_MINUTES);
        } catch (Exception ex) {
            emailCodeMapper.deleteById(record.getId());
            throw BizException.of(ErrorCode.EMAIL_SEND_FAILED);
        }

        log.info("EmailCode sent: purpose={}, email={} (valid {}m)", purpose, email, EXPIRE_MINUTES);
    }

    @Override
    public void verifyAndConsume(String email, EmailCodePurpose purpose, String code) {
        LocalDateTime nowUtc = LocalDateTime.ofInstant(Instant.now(), ZoneOffset.UTC);

        SysEmailCode record = emailCodeMapper.selectOne(new LambdaQueryWrapper<SysEmailCode>()
                .eq(SysEmailCode::getEmail, email)
                .eq(SysEmailCode::getPurpose, purpose.name())
                .isNull(SysEmailCode::getUsedAt)
                .orderByDesc(SysEmailCode::getCreatedAt)
                .last("LIMIT 1"));

        if (record == null) {
            throw BizException.of(ErrorCode.EMAIL_CODE_INVALID);
        }
        if (record.getExpiresAt() == null || record.getExpiresAt().isBefore(nowUtc)) {
            throw BizException.of(ErrorCode.EMAIL_CODE_INVALID);
        }

        String expected = record.getCodeHash();
        String actual = sha256Hex(code + ":" + record.getSalt());
        if (!actual.equalsIgnoreCase(expected)) {
            throw BizException.of(ErrorCode.EMAIL_CODE_INVALID);
        }

        // 原子消费：保证同一验证码仅能被一次并发请求标记为已使用；使用列名字符串（非 lambda）便于单元测试与 MyBatis-Plus 元数据初始化
        int updated = emailCodeMapper.update(null,
                new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<SysEmailCode>()
                        .eq("id", record.getId())
                        .isNull("used_at")
                        .set("used_at", nowUtc));
        if (updated != 1) {
            // 很可能已被其他请求消费
            throw BizException.of(ErrorCode.EMAIL_CODE_INVALID);
        }
    }

    private static String randomSalt(int len) {
        String chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) {
            sb.append(chars.charAt(RANDOM.nextInt(chars.length())));
        }
        return sb.toString();
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private void validateBusinessTarget(String email, EmailCodePurpose purpose) {
        Long count = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getEmail, email));
        boolean exists = count != null && count > 0;

        switch (purpose) {
            case REGISTER, CHANGE_EMAIL -> {
                if (exists) {
                    throw BizException.of(ErrorCode.USER_EMAIL_EXISTS);
                }
            }
            case RESET_PWD, CHANGE_PWD -> {
                if (!exists) {
                    throw BizException.of(ErrorCode.USER_NOT_FOUND);
                }
            }
        }
    }
}
