package com.zkx.fsrsvocab.modules.auth.service;

import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.entity.SysEmailCode;
import com.zkx.fsrsvocab.modules.auth.enums.EmailCodePurpose;
import com.zkx.fsrsvocab.modules.auth.mapper.SysEmailCodeMapper;
import com.zkx.fsrsvocab.modules.auth.mapper.SysUserMapper;
import com.zkx.fsrsvocab.modules.auth.service.impl.EmailCodeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * EmailCodeServiceImpl 单元测试
 */
@ExtendWith(MockitoExtension.class)
class EmailCodeServiceImplTest {

    @Mock
    private SysEmailCodeMapper emailCodeMapper;

    @Mock
    private SysUserMapper userMapper;

    @Mock
    private EmailSender emailSender;

    @InjectMocks
    private EmailCodeServiceImpl emailCodeService;

    private String testEmail;
    private EmailCodePurpose testPurpose;
    private String testIp;
    private String testUa;

    @BeforeEach
    void setUp() {
        testEmail = "test@example.com";
        testPurpose = EmailCodePurpose.REGISTER;
        testIp = "192.168.1.1";
        testUa = "Mozilla/5.0";

    }

    @Test
    void testSendCodeSuccess() {
        // Given
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(emailCodeMapper.selectOne(any())).thenReturn(null);
        when(emailCodeMapper.selectCount(any())).thenReturn(0L);
        when(emailCodeMapper.insert(any(SysEmailCode.class))).thenReturn(1);

        // When
        assertDoesNotThrow(() -> {
            emailCodeService.sendCode(testEmail, testPurpose, testIp, testUa);
        });

        // Then
        verify(emailCodeMapper).insert(any(SysEmailCode.class));
        verify(emailSender).sendVerificationCode(eq(testEmail), anyString(), eq(testPurpose), eq(10));
    }

    @Test
    void testSendCodeRateLimitMinute() {
        when(userMapper.selectCount(any())).thenReturn(0L);
        // Given - 1分钟内已发送
        SysEmailCode recentCode = new SysEmailCode();
        recentCode.setCreatedAt(LocalDateTime.now().minusSeconds(30));
        when(emailCodeMapper.selectOne(any())).thenReturn(recentCode);

        // When & Then
        BizException exception = assertThrows(BizException.class, () -> {
            emailCodeService.sendCode(testEmail, testPurpose, testIp, testUa);
        });
        assertEquals(ErrorCode.EMAIL_CODE_RATE_LIMIT, exception.getErrorCode());
        verify(emailCodeMapper, never()).insert(any(SysEmailCode.class));
        verify(emailSender, never()).sendVerificationCode(anyString(), anyString(), any(), anyInt());
    }

    @Test
    void testSendCodeRateLimitHourlyEmail() {
        when(userMapper.selectCount(any())).thenReturn(0L);
        // Given - 1小时内已发送5次
        when(emailCodeMapper.selectOne(any())).thenReturn(null);
        when(emailCodeMapper.selectCount(any()))
                .thenReturn(5L); // 第一次查询：邮箱限制

        // When & Then
        BizException exception = assertThrows(BizException.class, () -> {
            emailCodeService.sendCode(testEmail, testPurpose, testIp, testUa);
        });
        assertEquals(ErrorCode.EMAIL_CODE_RATE_LIMIT, exception.getErrorCode());
        assertTrue(exception.getMessage().contains("同一邮箱"));
        verify(emailCodeMapper, never()).insert(any(SysEmailCode.class));
        verify(emailSender, never()).sendVerificationCode(anyString(), anyString(), any(), anyInt());
    }

    @Test
    void testSendCodeRateLimitHourlyIP() {
        when(userMapper.selectCount(any())).thenReturn(0L);
        // Given - 1小时内同一IP已发送10次
        when(emailCodeMapper.selectOne(any())).thenReturn(null);
        when(emailCodeMapper.selectCount(any()))
                .thenReturn(0L) // 第一次查询：邮箱限制通过
                .thenReturn(10L); // 第二次查询：IP限制触发

        // When & Then
        BizException exception = assertThrows(BizException.class, () -> {
            emailCodeService.sendCode(testEmail, testPurpose, testIp, testUa);
        });
        assertEquals(ErrorCode.EMAIL_CODE_RATE_LIMIT, exception.getErrorCode());
        assertTrue(exception.getMessage().contains("同一IP"));
        verify(emailCodeMapper, never()).insert(any(SysEmailCode.class));
        verify(emailSender, never()).sendVerificationCode(anyString(), anyString(), any(), anyInt());
    }

    @Test
    void testVerifyAndConsumeSuccess() {
        // Given
        String code = "123456";
        SysEmailCode emailCode = new SysEmailCode();
        emailCode.setId(1L);
        emailCode.setEmail(testEmail);
        emailCode.setPurpose(testPurpose.name());
        emailCode.setSalt("testSalt");
        emailCode.setCodeHash(generateHash(code, "testSalt"));
        emailCode.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        emailCode.setUsedAt(null);

        when(emailCodeMapper.selectOne(any())).thenReturn(emailCode);
        when(emailCodeMapper.update(any(), any())).thenReturn(1);

        // When
        assertDoesNotThrow(() -> {
            emailCodeService.verifyAndConsume(testEmail, testPurpose, code);
        });

        // Then
        verify(emailCodeMapper).update(any(), any());
    }

    @Test
    void testVerifyAndConsumeCodeNotFound() {
        // Given
        when(emailCodeMapper.selectOne(any())).thenReturn(null);

        // When & Then
        BizException exception = assertThrows(BizException.class, () -> {
            emailCodeService.verifyAndConsume(testEmail, testPurpose, "123456");
        });
        assertEquals(ErrorCode.EMAIL_CODE_INVALID, exception.getErrorCode());
    }

    @Test
    void testVerifyAndConsumeCodeExpired() {
        // Given
        SysEmailCode emailCode = new SysEmailCode();
        emailCode.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        when(emailCodeMapper.selectOne(any())).thenReturn(emailCode);

        // When & Then
        BizException exception = assertThrows(BizException.class, () -> {
            emailCodeService.verifyAndConsume(testEmail, testPurpose, "123456");
        });
        assertEquals(ErrorCode.EMAIL_CODE_INVALID, exception.getErrorCode());
    }

    @Test
    void testVerifyAndConsumeWrongCode() {
        // Given
        String correctCode = "123456";
        String wrongCode = "654321";
        SysEmailCode emailCode = new SysEmailCode();
        emailCode.setEmail(testEmail);
        emailCode.setPurpose(testPurpose.name());
        emailCode.setSalt("testSalt");
        emailCode.setCodeHash(generateHash(correctCode, "testSalt"));
        emailCode.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        emailCode.setUsedAt(null);

        when(emailCodeMapper.selectOne(any())).thenReturn(emailCode);

        // When & Then
        BizException exception = assertThrows(BizException.class, () -> {
            emailCodeService.verifyAndConsume(testEmail, testPurpose, wrongCode);
        });
        assertEquals(ErrorCode.EMAIL_CODE_INVALID, exception.getErrorCode());
    }

    @Test
    void testSendCodeChangeEmailWhenEmailExists() {
        when(userMapper.selectCount(any())).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> emailCodeService.sendCode(testEmail, EmailCodePurpose.CHANGE_EMAIL, testIp, testUa));

        assertEquals(ErrorCode.USER_EMAIL_EXISTS, exception.getErrorCode());
        verify(emailCodeMapper, never()).insert(any(SysEmailCode.class));
    }

    @Test
    void testSendCodeResetPasswordUserNotFound() {
        when(userMapper.selectCount(any())).thenReturn(0L);

        BizException exception = assertThrows(BizException.class,
                () -> emailCodeService.sendCode(testEmail, EmailCodePurpose.RESET_PWD, testIp, testUa));

        assertEquals(ErrorCode.USER_NOT_FOUND, exception.getErrorCode());
        verify(emailCodeMapper, never()).insert(any(SysEmailCode.class));
    }

    private String generateHash(String code, String salt) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest((code + ":" + salt).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
