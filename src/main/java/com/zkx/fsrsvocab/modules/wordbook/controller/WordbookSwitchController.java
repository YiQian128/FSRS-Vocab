package com.zkx.fsrsvocab.modules.wordbook.controller;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.config.security.jwt.JwtUserPrincipal;
import com.zkx.fsrsvocab.modules.ws.service.WsBroadcaster;
import com.zkx.fsrsvocab.modules.wordbook.dto.SwitchWordbookResp;
import com.zkx.fsrsvocab.modules.wordbook.service.WordbookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 词书切换的终态 REST 路由（Batch 6A）。
 *
 * <p>硬性约定：仅存在一条切换路由：POST /api/wordbook/switch。
 */
@Tag(name = "wordbook-switch-controller", description = "词书切换")
@RestController
@RequestMapping("/api/wordbook")
@RequiredArgsConstructor
public class WordbookSwitchController {

    private final WordbookService wordbookService;
    private final WsBroadcaster wsBroadcaster;

    @Operation(
        summary = "切换当前词书（终态路由，仅此一条）",
        description = "切换用户当前学习的词书。\n\n" +
                      "**功能说明**:\n" +
                      "- 切换后，用户的学习进度、统计数据等都会基于新词书\n" +
                      "- 切换成功后会通过 WebSocket 实时推送给用户的所有在线设备\n" +
                      "- 原词书的学习进度会被保留，切换回来时可以继续学习\n\n" +
                      "**请求参数**:\n" +
                      "- wordbookId: 目标词书的 ID（必填）\n\n" +
                      "**权限要求**: 需要 JWT 认证\n\n" +
                      "**返回值**: 返回切换后的词书信息和相关统计数据\n\n" +
                      "**注意**: 这是系统中唯一的词书切换接口，确保词书切换逻辑的统一性"
    )
    @PostMapping("/switch")
    public ApiResponse<SwitchWordbookResp> switchWordbook(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @RequestBody @Valid WordbookSwitchReq req
    ) {
        // 强约束：此接口必须在认证上下文下调用；不允许 principal 为空后继续执行业务（避免静态 NPE 风险）。
        if (principal == null) {
            throw BizException.of(ErrorCode.AUTH_UNAUTHORIZED);
        }
        Long userId = principal.getUserId();
        SwitchWordbookResp resp = wordbookService.switchWordbook(userId, req.getWordbookId());

        // 广播必须在事务提交后执行
        wsBroadcaster.broadcastWordbookSwitchedBundleAfterCommit(userId, null, req.getWordbookId());
        return ApiResponse.ok(resp);
    }

    @Data
    public static class WordbookSwitchReq {
        @NotNull
        private Long wordbookId;
    }
}
