package com.zkx.fsrsvocab.modules.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.config.security.jwt.JwtTokenProvider;
import com.zkx.fsrsvocab.config.security.jwt.JwtUserPrincipal;
import com.zkx.fsrsvocab.modules.auth.dto.AuthTokenResp;
import com.zkx.fsrsvocab.modules.auth.dto.ChangeEmailReq;
import com.zkx.fsrsvocab.modules.auth.dto.ChangeNicknameReq;
import com.zkx.fsrsvocab.modules.auth.dto.ChangePasswordReq;
import com.zkx.fsrsvocab.modules.auth.dto.LoginReq;
import com.zkx.fsrsvocab.modules.auth.dto.RegisterReq;
import com.zkx.fsrsvocab.modules.auth.dto.ResetPwdReq;
import com.zkx.fsrsvocab.modules.auth.dto.UserProfileResp;
import com.zkx.fsrsvocab.modules.auth.entity.SysUser;
import com.zkx.fsrsvocab.modules.auth.enums.EmailCodePurpose;
import com.zkx.fsrsvocab.modules.auth.mapper.SysUserMapper;
import com.zkx.fsrsvocab.modules.auth.service.AuthService;
import com.zkx.fsrsvocab.modules.auth.service.EmailCodeService;
import com.zkx.fsrsvocab.modules.auth.service.UserSettingsService;
import java.time.LocalDateTime;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final SysUserMapper userMapper;
    private final UserSettingsService userSettingsService;
    private final EmailCodeService emailCodeService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    @Override
    @Transactional
    public AuthTokenResp register(RegisterReq req) {
        emailCodeService.verifyAndConsume(req.getEmail(), EmailCodePurpose.REGISTER, req.getCode());

        Long emailCnt = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getEmail, req.getEmail()));
        if (emailCnt != null && emailCnt > 0) {
            throw BizException.of(ErrorCode.USER_EMAIL_EXISTS);
        }

        Long nickCnt = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getNickname, req.getNickname()));
        if (nickCnt != null && nickCnt > 0) {
            throw BizException.of(ErrorCode.USER_NICKNAME_EXISTS);
        }

        SysUser user = new SysUser();
        user.setEmail(req.getEmail());
        user.setNickname(req.getNickname());
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setStatus(1);
        user.setEmailVerified(1);
        user.setPasswordVersion(1);
        userMapper.insert(user);

        userSettingsService.getOrCreateEntity(user.getId());

        log.info("User registered successfully: userId={}, email={}, nickname={}",
                user.getId(), user.getEmail(), user.getNickname());

        return buildAuthTokenResp(user);
    }

    @Override
    public AuthTokenResp login(LoginReq req) {
        boolean isEmail = isEmailAccount(req.getAccount());

        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(isEmail ? SysUser::getEmail : SysUser::getNickname, req.getAccount()));

        if (user == null || !passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            if (user == null) {
                log.warn("Login failed: user not found, account={}", req.getAccount());
            } else {
                log.warn("Login failed: wrong password, userId={}, account={}", user.getId(), req.getAccount());
            }
            throw BizException.of(ErrorCode.LOGIN_FAILED);
        }

        log.info("User logged in successfully: userId={}, email={}, nickname={}",
                user.getId(), user.getEmail(), user.getNickname());

        return buildAuthTokenResp(user);
    }

    private boolean isEmailAccount(String account) {
        if (account == null || account.isBlank()) {
            return false;
        }
        return EMAIL_PATTERN.matcher(account).matches();
    }

    @Override
    @Transactional
    public String resetPassword(ResetPwdReq req) {
        emailCodeService.verifyAndConsume(req.getEmail(), EmailCodePurpose.RESET_PWD, req.getCode());

        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getEmail, req.getEmail()));

        if (user == null) {
            throw BizException.of(ErrorCode.USER_NOT_FOUND);
        }

        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        user.setPasswordVersion(nextPasswordVersion(user));
        userMapper.updateById(user);

        log.info("Password reset successfully: userId={}, email={}", user.getId(), user.getEmail());

        return "OK";
    }

    @Override
    @Transactional
    public AuthTokenResp changeNickname(Long userId, ChangeNicknameReq req) {
        String newNickname = req.getNewNickname() == null ? "" : req.getNewNickname().trim();

        if (newNickname.length() < 2 || newNickname.length() > 50) {
            throw BizException.of(ErrorCode.PARAM_ERROR, "newNickname length must be 2~50");
        }

        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.of(ErrorCode.USER_NOT_FOUND);
        }
        if (user.getNickname() != null && user.getNickname().equals(newNickname)) {
            throw BizException.of(ErrorCode.PARAM_ERROR, "newNickname cannot be the same as current nickname");
        }

        Long nicknameCnt = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getNickname, newNickname)
                .ne(SysUser::getId, userId));
        if (nicknameCnt != null && nicknameCnt > 0) {
            throw BizException.of(ErrorCode.USER_NICKNAME_EXISTS);
        }

        user.setNickname(newNickname);
        user.setNicknameChangedAt(LocalDateTime.now());
        userMapper.updateById(user);

        log.info("Nickname changed successfully: userId={}, newNickname={}", user.getId(), user.getNickname());

        return buildAuthTokenResp(user);
    }

    @Override
    @Transactional
    public AuthTokenResp changePassword(Long userId, ChangePasswordReq req) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.of(ErrorCode.USER_NOT_FOUND);
        }
        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPasswordHash())) {
            throw BizException.of(ErrorCode.PASSWORD_WRONG);
        }
        if (passwordEncoder.matches(req.getNewPassword(), user.getPasswordHash())) {
            throw BizException.of(ErrorCode.PARAM_ERROR, "newPassword cannot be the same as current password");
        }

        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        user.setPasswordVersion(nextPasswordVersion(user));
        userMapper.updateById(user);

        log.info("Password changed successfully: userId={}", user.getId());

        return buildAuthTokenResp(user);
    }

    @Override
    @Transactional
    public AuthTokenResp changeEmail(Long userId, ChangeEmailReq req) {
        String newEmail = req.getNewEmail().trim();

        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.of(ErrorCode.USER_NOT_FOUND);
        }
        if (user.getEmail() != null && user.getEmail().equalsIgnoreCase(newEmail)) {
            throw BizException.of(ErrorCode.PARAM_ERROR, "newEmail cannot be the same as current email");
        }

        Long emailCnt = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getEmail, newEmail)
                .ne(SysUser::getId, userId));
        if (emailCnt != null && emailCnt > 0) {
            throw BizException.of(ErrorCode.USER_EMAIL_EXISTS);
        }

        emailCodeService.verifyAndConsume(newEmail, EmailCodePurpose.CHANGE_EMAIL, req.getCode());

        user.setEmail(newEmail);
        user.setEmailVerified(1);
        user.setPasswordVersion(nextPasswordVersion(user));
        userMapper.updateById(user);

        log.info("Email changed successfully: userId={}, newEmail={}", user.getId(), user.getEmail());

        return buildAuthTokenResp(user);
    }

    @Override
    public UserProfileResp me(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.of(ErrorCode.USER_NOT_FOUND);
        }
        return new UserProfileResp(user.getId(), user.getEmail(), user.getNickname());
    }

    private AuthTokenResp buildAuthTokenResp(SysUser user) {
        UserProfileResp profile = new UserProfileResp(user.getId(), user.getEmail(), user.getNickname());
        String token = jwtTokenProvider.generateAccessToken(
                new JwtUserPrincipal(user.getId(), user.getEmail(), user.getNickname(), user.getPasswordVersion()));
        return new AuthTokenResp(token, "Bearer", jwtTokenProvider.accessTokenTtlSeconds(), profile);
    }

    private int nextPasswordVersion(SysUser user) {
        return user.getPasswordVersion() == null ? 1 : user.getPasswordVersion() + 1;
    }
}
