package com.zkx.fsrsvocab.modules.auth.service;

import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.config.security.jwt.JwtTokenProvider;
import com.zkx.fsrsvocab.modules.auth.dto.AuthTokenResp;
import com.zkx.fsrsvocab.modules.auth.dto.ChangeEmailReq;
import com.zkx.fsrsvocab.modules.auth.dto.ChangeNicknameReq;
import com.zkx.fsrsvocab.modules.auth.dto.ChangePasswordReq;
import com.zkx.fsrsvocab.modules.auth.dto.LoginReq;
import com.zkx.fsrsvocab.modules.auth.dto.RegisterReq;
import com.zkx.fsrsvocab.modules.auth.entity.SysUser;
import com.zkx.fsrsvocab.modules.auth.enums.EmailCodePurpose;
import com.zkx.fsrsvocab.modules.auth.mapper.SysUserMapper;
import com.zkx.fsrsvocab.modules.auth.service.impl.AuthServiceImpl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AuthServiceImpl 单元测试
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private SysUserMapper userMapper;

    @Mock
    private UserSettingsService userSettingsService;

    @Mock
    private EmailCodeService emailCodeService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @InjectMocks
    private AuthServiceImpl authService;

    private RegisterReq registerReq;
    private ChangeEmailReq changeEmailReq;
    private ChangeNicknameReq changeNicknameReq;
    private ChangePasswordReq changePasswordReq;
    private LoginReq loginReq;
    private SysUser testUser;

    @BeforeEach
    void setUp() {
        registerReq = new RegisterReq();
        registerReq.setEmail("test@example.com");
        registerReq.setNickname("testuser");
        registerReq.setPassword("password123");
        registerReq.setCode("123456");

        loginReq = new LoginReq();
        loginReq.setAccount("test@example.com");
        loginReq.setPassword("password123");

        changeEmailReq = new ChangeEmailReq();
        changeEmailReq.setNewEmail("next@example.com");
        changeEmailReq.setCode("654321");

        changeNicknameReq = new ChangeNicknameReq();
        changeNicknameReq.setNewNickname("updated-user");

        changePasswordReq = new ChangePasswordReq();
        changePasswordReq.setCurrentPassword("password123");
        changePasswordReq.setNewPassword("nextPassword123");

        testUser = new SysUser();
        testUser.setId(1L);
        testUser.setEmail("test@example.com");
        testUser.setNickname("testuser");
        testUser.setPasswordHash("$2a$10$hashedPassword");
        testUser.setStatus(1);
    }

    @Test
    void testRegisterSuccess() {
        // Given
        doNothing().when(emailCodeService).verifyAndConsume(anyString(), any(EmailCodePurpose.class), anyString());
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$hashedPassword");
        when(userMapper.insert(any(SysUser.class))).thenAnswer(invocation -> {
            SysUser user = invocation.getArgument(0);
            user.setId(1L);
            return 1;
        });
        when(jwtTokenProvider.generateAccessToken(any())).thenReturn("test-token");
        when(jwtTokenProvider.accessTokenTtlSeconds()).thenReturn(3600L);

        // When
        AuthTokenResp response = authService.register(registerReq);

        // Then
        assertNotNull(response);
        assertEquals("test-token", response.getAccessToken());
        assertEquals("Bearer", response.getTokenType());
        verify(emailCodeService).verifyAndConsume(registerReq.getEmail(), EmailCodePurpose.REGISTER,
                registerReq.getCode());
        verify(userMapper, times(2)).selectCount(any());
        verify(userMapper).insert(any(SysUser.class));
        verify(userSettingsService).getOrCreateEntity(1L);
    }

    @Test
    void testRegisterEmailExists() {
        // Given
        doNothing().when(emailCodeService).verifyAndConsume(anyString(), any(EmailCodePurpose.class), anyString());
        when(userMapper.selectCount(any())).thenReturn(1L);

        // When & Then
        BizException exception = assertThrows(BizException.class, () -> {
            authService.register(registerReq);
        });
        assertEquals(ErrorCode.USER_EMAIL_EXISTS, exception.getErrorCode());
    }

    @Test
    void testLoginWithEmailSuccess() {
        // Given
        when(userMapper.selectOne(any())).thenReturn(testUser);
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);
        when(jwtTokenProvider.generateAccessToken(any())).thenReturn("test-token");
        when(jwtTokenProvider.accessTokenTtlSeconds()).thenReturn(3600L);

        // When
        AuthTokenResp response = authService.login(loginReq);

        // Then
        assertNotNull(response);
        assertEquals("test-token", response.getAccessToken());
        assertEquals("Bearer", response.getTokenType());
        verify(userMapper).selectOne(any());
        verify(passwordEncoder).matches(loginReq.getPassword(), testUser.getPasswordHash());
    }

    @Test
    void testLoginWithNicknameSuccess() {
        // Given
        loginReq.setAccount("testuser");
        when(userMapper.selectOne(any())).thenReturn(testUser);
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);
        when(jwtTokenProvider.generateAccessToken(any())).thenReturn("test-token");
        when(jwtTokenProvider.accessTokenTtlSeconds()).thenReturn(3600L);

        // When
        AuthTokenResp response = authService.login(loginReq);

        // Then
        assertNotNull(response);
        assertEquals("test-token", response.getAccessToken());
        verify(userMapper).selectOne(any());
    }

    @Test
    void testLoginUserNotFound() {
        // Given
        when(userMapper.selectOne(any())).thenReturn(null);

        // When & Then
        BizException exception = assertThrows(BizException.class, () -> {
            authService.login(loginReq);
        });
        assertEquals(ErrorCode.LOGIN_FAILED, exception.getErrorCode());
    }

    @Test
    void testLoginWrongPassword() {
        // Given
        when(userMapper.selectOne(any())).thenReturn(testUser);
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

        // When & Then
        BizException exception = assertThrows(BizException.class, () -> {
            authService.login(loginReq);
        });
        assertEquals(ErrorCode.LOGIN_FAILED, exception.getErrorCode());
    }

    @Test
    void testChangeEmailSuccess() {
        doNothing().when(emailCodeService).verifyAndConsume(anyString(), any(EmailCodePurpose.class), anyString());
        when(userMapper.selectById(1L)).thenReturn(testUser);
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(userMapper.updateById(any(SysUser.class))).thenAnswer(invocation -> 1);
        when(jwtTokenProvider.generateAccessToken(any())).thenReturn("new-token");
        when(jwtTokenProvider.accessTokenTtlSeconds()).thenReturn(3600L);

        AuthTokenResp response = authService.changeEmail(1L, changeEmailReq);

        assertNotNull(response);
        assertEquals("new-token", response.getAccessToken());
        assertEquals("next@example.com", response.getProfile().getEmail());
        verify(emailCodeService).verifyAndConsume("next@example.com", EmailCodePurpose.CHANGE_EMAIL, "654321");
        verify(userMapper).updateById(any(SysUser.class));
    }

    @Test
    void testChangeNicknameSuccess() {
        changeNicknameReq.setNewNickname("  updated-user  ");
        when(userMapper.selectById(1L)).thenReturn(testUser);
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(userMapper.updateById(any(SysUser.class))).thenAnswer(invocation -> 1);
        when(jwtTokenProvider.generateAccessToken(any())).thenReturn("nickname-token");
        when(jwtTokenProvider.accessTokenTtlSeconds()).thenReturn(3600L);

        AuthTokenResp response = authService.changeNickname(1L, changeNicknameReq);

        assertNotNull(response);
        assertEquals("nickname-token", response.getAccessToken());
        assertEquals("updated-user", response.getProfile().getNickname());
        assertEquals("updated-user", testUser.getNickname());
        verify(userMapper).updateById(any(SysUser.class));
    }

    @Test
    void testChangeNicknameExists() {
        when(userMapper.selectById(1L)).thenReturn(testUser);
        when(userMapper.selectCount(any())).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> authService.changeNickname(1L, changeNicknameReq));

        assertEquals(ErrorCode.USER_NICKNAME_EXISTS, exception.getErrorCode());
        verify(userMapper, never()).updateById(any(SysUser.class));
    }

    @Test
    void testChangeNicknameSameAsCurrent() {
        changeNicknameReq.setNewNickname("testuser");
        when(userMapper.selectById(1L)).thenReturn(testUser);

        BizException exception = assertThrows(BizException.class,
                () -> authService.changeNickname(1L, changeNicknameReq));

        assertEquals(ErrorCode.PARAM_ERROR, exception.getErrorCode());
        verify(userMapper, never()).selectCount(any());
        verify(userMapper, never()).updateById(any(SysUser.class));
    }

    @Test
    void testChangeNicknameTrimmedTooShort() {
        changeNicknameReq.setNewNickname("  a  ");

        BizException exception = assertThrows(BizException.class,
                () -> authService.changeNickname(1L, changeNicknameReq));

        assertEquals(ErrorCode.PARAM_ERROR, exception.getErrorCode());
        verify(userMapper, never()).selectById(any());
        verify(userMapper, never()).updateById(any(SysUser.class));
    }

    @Test
    void testChangePasswordSuccess() {
        when(userMapper.selectById(1L)).thenReturn(testUser);
        when(passwordEncoder.matches("password123", testUser.getPasswordHash())).thenReturn(true);
        when(passwordEncoder.matches("nextPassword123", testUser.getPasswordHash())).thenReturn(false);
        when(passwordEncoder.encode("nextPassword123")).thenReturn("$2a$10$newHash");
        when(userMapper.updateById(any(SysUser.class))).thenAnswer(invocation -> 1);
        when(jwtTokenProvider.generateAccessToken(any())).thenReturn("password-token");
        when(jwtTokenProvider.accessTokenTtlSeconds()).thenReturn(3600L);

        AuthTokenResp response = authService.changePassword(1L, changePasswordReq);

        assertNotNull(response);
        assertEquals("password-token", response.getAccessToken());
        assertEquals("$2a$10$newHash", testUser.getPasswordHash());
        verify(userMapper).updateById(any(SysUser.class));
    }

    @Test
    void testChangePasswordWrongCurrentPassword() {
        when(userMapper.selectById(1L)).thenReturn(testUser);
        when(passwordEncoder.matches("password123", testUser.getPasswordHash())).thenReturn(false);

        BizException exception = assertThrows(BizException.class,
                () -> authService.changePassword(1L, changePasswordReq));

        assertEquals(ErrorCode.PASSWORD_WRONG, exception.getErrorCode());
        verify(userMapper, never()).updateById(any(SysUser.class));
    }

    @Test
    void testChangePasswordSameAsCurrent() {
        changePasswordReq.setNewPassword("password123");
        when(userMapper.selectById(1L)).thenReturn(testUser);
        when(passwordEncoder.matches("password123", testUser.getPasswordHash())).thenReturn(true);

        BizException exception = assertThrows(BizException.class,
                () -> authService.changePassword(1L, changePasswordReq));

        assertEquals(ErrorCode.PARAM_ERROR, exception.getErrorCode());
        verify(userMapper, never()).updateById(any(SysUser.class));
    }

    @Test
    void testChangeEmailExists() {
        when(userMapper.selectById(1L)).thenReturn(testUser);
        when(userMapper.selectCount(any())).thenReturn(1L);

        BizException exception = assertThrows(BizException.class, () -> authService.changeEmail(1L, changeEmailReq));
        assertEquals(ErrorCode.USER_EMAIL_EXISTS, exception.getErrorCode());
        verify(emailCodeService, never()).verifyAndConsume(anyString(), any(EmailCodePurpose.class), anyString());
    }

    @Test
    void testChangeEmailSameAsCurrent() {
        changeEmailReq.setNewEmail("test@example.com");
        when(userMapper.selectById(1L)).thenReturn(testUser);

        BizException exception = assertThrows(BizException.class, () -> authService.changeEmail(1L, changeEmailReq));

        assertEquals(ErrorCode.PARAM_ERROR, exception.getErrorCode());
        verify(userMapper, never()).selectCount(any());
        verify(emailCodeService, never()).verifyAndConsume(anyString(), any(EmailCodePurpose.class), anyString());
    }

    @Test
    void testMeSuccess() {
        // Given
        when(userMapper.selectById(1L)).thenReturn(testUser);

        // When
        var profile = authService.me(1L);

        // Then
        assertNotNull(profile);
        assertEquals(testUser.getId(), profile.getUserId());
        assertEquals(testUser.getEmail(), profile.getEmail());
        assertEquals(testUser.getNickname(), profile.getNickname());
    }

    @Test
    void testMeUserNotFound() {
        // Given
        when(userMapper.selectById(1L)).thenReturn(null);

        // When & Then
        BizException exception = assertThrows(BizException.class, () -> {
            authService.me(1L);
        });
        assertEquals(ErrorCode.USER_NOT_FOUND, exception.getErrorCode());
    }
}
