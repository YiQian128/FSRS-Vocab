package com.zkx.fsrsvocab.modules.auth.controller;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import com.zkx.fsrsvocab.config.security.jwt.JwtUserPrincipal;
import com.zkx.fsrsvocab.modules.auth.dto.UpdateUserSettingsReq;
import com.zkx.fsrsvocab.modules.auth.dto.UserSettingsResp;
import com.zkx.fsrsvocab.modules.auth.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.ws.service.WsBroadcaster;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * UserSettingsController：用户设置接口层
 * <p>
 * 负责用户设置的查询和更新
 */
@Tag(name = "user-settings-controller", description = "用户设置")
@RestController
@RequestMapping("/api/user/settings")
@RequiredArgsConstructor
public class UserSettingsController {

    private final UserSettingsService userSettingsService;
    private final WsBroadcaster wsBroadcaster;

    @Operation(
        summary = "获取当前用户设置（JWT）",
        description = "获取当前登录用户的个性化设置信息。\n\n" +
                      "**返回数据**:\n" +
                      "- 用户的学习偏好设置\n" +
                      "- 界面显示配置\n" +
                      "- 通知设置等\n\n" +
                      "**权限要求**: 需要 JWT 认证\n\n" +
                      "**注意**: 此接口仅返回当前登录用户自己的设置，无法查看其他用户的设置"
    )
    @GetMapping
    public ApiResponse<UserSettingsResp> get(@AuthenticationPrincipal JwtUserPrincipal principal) {
        return ApiResponse.ok(userSettingsService.get(principal.getUserId()));
    }

    @Operation(
        summary = "更新当前用户设置（JWT，支持部分更新）",
        description = "更新当前登录用户的个性化设置。\n\n" +
                      "**功能特性**:\n" +
                      "- 支持部分更新，只需传入需要修改的字段\n" +
                      "- 未传入的字段保持原值不变\n" +
                      "- 更新成功后会通过 WebSocket 实时推送给用户的所有在线设备\n\n" +
                      "**权限要求**: 需要 JWT 认证\n\n" +
                      "**返回值**: 返回更新后的完整设置信息\n\n" +
                      "**注意**: 设置更新会立即生效，并同步到用户的所有登录设备"
    )
    @PutMapping
    public ApiResponse<UserSettingsResp> update(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @RequestBody @Valid UpdateUserSettingsReq req
    ) {
        UserSettingsResp resp = userSettingsService.update(principal.getUserId(), req);
        wsBroadcaster.broadcastSettingsUpdatedAfterCommit(principal.getUserId(), null, resp);
        return ApiResponse.ok(resp);
    }
}
