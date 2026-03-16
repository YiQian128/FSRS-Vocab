package com.zkx.fsrsvocab.modules.auth.controller;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import com.zkx.fsrsvocab.config.security.jwt.JwtTokenProvider;
import com.zkx.fsrsvocab.config.security.jwt.JwtUserPrincipal;
import com.zkx.fsrsvocab.modules.auth.dto.AuthTokenResp;
import com.zkx.fsrsvocab.modules.auth.dto.ChangeEmailReq;
import com.zkx.fsrsvocab.modules.auth.dto.ChangeNicknameReq;
import com.zkx.fsrsvocab.modules.auth.dto.ChangePasswordReq;
import com.zkx.fsrsvocab.modules.auth.dto.LoginReq;
import com.zkx.fsrsvocab.modules.auth.dto.RegisterReq;
import com.zkx.fsrsvocab.modules.auth.dto.ResetPwdReq;
import com.zkx.fsrsvocab.modules.auth.dto.SendEmailCodeReq;
import com.zkx.fsrsvocab.modules.auth.dto.UserProfileResp;
import com.zkx.fsrsvocab.modules.auth.service.AuthService;
import com.zkx.fsrsvocab.modules.auth.service.EmailCodeService;
import com.zkx.fsrsvocab.modules.auth.service.TokenBlacklistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "auth-controller", description = "用户认证")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final EmailCodeService emailCodeService;
    private final AuthService authService;
    private final TokenBlacklistService tokenBlacklistService;
    private final JwtTokenProvider jwtTokenProvider;

    @Operation(summary = "发送邮箱验证码")
    @PostMapping("/email/code")
    public ApiResponse<String> sendEmailCode(
            @RequestBody @Valid SendEmailCodeReq req,
            HttpServletRequest request) {
        String ip = clientIp(request);
        String ua = request.getHeader("User-Agent");
        emailCodeService.sendCode(req.getEmail(), req.getPurpose(), ip, ua);
        return ApiResponse.ok("SENT");
    }

    @Operation(summary = "注册")
    @PostMapping("/register")
    public ApiResponse<AuthTokenResp> register(@RequestBody @Valid RegisterReq req) {
        return ApiResponse.ok(authService.register(req));
    }

    @Operation(summary = "登录")
    @PostMapping("/login")
    public ApiResponse<AuthTokenResp> login(@RequestBody @Valid LoginReq req) {
        return ApiResponse.ok(authService.login(req));
    }

    @Operation(summary = "重置密码")
    @PostMapping("/password/reset")
    public ApiResponse<String> resetPassword(@RequestBody @Valid ResetPwdReq req) {
        return ApiResponse.ok(authService.resetPassword(req));
    }

    @Operation(summary = "修改昵称")
    @PostMapping("/nickname/change")
    public ApiResponse<AuthTokenResp> changeNickname(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @RequestBody @Valid ChangeNicknameReq req) {
        return ApiResponse.ok(authService.changeNickname(principal.getUserId(), req));
    }

    @Operation(summary = "修改密码")
    @PostMapping("/password/change")
    public ApiResponse<AuthTokenResp> changePassword(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @RequestBody @Valid ChangePasswordReq req) {
        return ApiResponse.ok(authService.changePassword(principal.getUserId(), req));
    }

    @Operation(summary = "修改登录邮箱")
    @PostMapping("/email/change")
    public ApiResponse<AuthTokenResp> changeEmail(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @RequestBody @Valid ChangeEmailReq req) {
        return ApiResponse.ok(authService.changeEmail(principal.getUserId(), req));
    }

    @Operation(summary = "获取当前用户信息")
    @GetMapping("/me")
    public ApiResponse<UserProfileResp> me(@AuthenticationPrincipal JwtUserPrincipal principal) {
        return ApiResponse.ok(authService.me(principal.getUserId()));
    }

    @Operation(summary = "登出")
    @PostMapping("/logout")
    public ApiResponse<String> logout(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            String jti = jwtTokenProvider.getJti(token);
            long exp = jwtTokenProvider.getExpiration(token);
            if (jti != null && exp > 0) {
                tokenBlacklistService.addToBlacklist(jti, exp);
            }
        }
        return ApiResponse.ok("OK");
    }

    private String clientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Real-IP");
        if (ip != null && !ip.isBlank()) {
            return ip.trim();
        }

        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }

        return request.getRemoteAddr();
    }
}