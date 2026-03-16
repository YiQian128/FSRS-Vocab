package com.zkx.fsrsvocab.modules.study.controller;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import com.zkx.fsrsvocab.config.security.jwt.JwtUserPrincipal;
import com.zkx.fsrsvocab.modules.study.dto.StudySummaryResp;
import com.zkx.fsrsvocab.modules.study.service.StudySummaryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * StudyController：study 模块的 HTTP 接口层。
 * <p>
 * 负责参数接收与基础校验，并将请求转交给 Service；鉴权上下文来自 JWT。
 * <p>
 * 主要端点（6B 后仅保留资源型读取，禁止轮询）：
 * - GET /summary
 * <p>
 * 原则：接口层不直接写业务状态；事务边界在 Service 层。
 * <p>
 * 源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/controller/StudyController.java`
 */

@Tag(name = "study-controller", description = "学习管理")
@RestController
@RequestMapping("/api/study")
@RequiredArgsConstructor
public class StudyController {
    private final StudySummaryService studySummaryService;

    @Operation(summary = "首页学习汇总（dueCount/newAvailableCount/hasActiveGroup/nextDueAt）", description = "获取用户在指定词书的学习汇总信息，用于首页展示。\n\n"
            +
            "**返回数据**:\n" +
            "- dueCount: 待复习单词数（已到复习时间的单词）\n" +
            "- newAvailableCount: 可学习的新单词数\n" +
            "- hasActiveGroup: 是否有正在进行的学习组\n" +
            "- nextDueAt: 下次复习时间（最近一个待复习单词的时间）\n\n" +
            "**请求参数**:\n" +
            "- wordbookId: 词书 ID（必填，查询参数）\n\n" +
            "**权限要求**: 需要 JWT 认证\n\n" +
            "**使用场景**:\n" +
            "- 首页展示今日学习任务\n" +
            "- 判断是否有待学习/复习的内容\n" +
            "- 显示下次复习提醒\n\n" +
            "**重要说明**:\n" +
            "- 此接口为资源型读取接口，不应用于轮询\n" +
            "- 学习状态变化会通过 WebSocket 主动推送\n" +
            "- 建议在页面加载时调用一次，后续通过 WebSocket 更新\n\n" +
            "**注意**:\n" +
            "- 统计数据基于用户在指定词书的学习进度\n" +
            "- **Study 模块接口要求显式传入 `wordbookId`**（或依赖用户设置），不会像 Words 浏览接口那样自动 fallback 到默认词书。")
    @GetMapping("/summary")
    public ApiResponse<StudySummaryResp> summary(@AuthenticationPrincipal JwtUserPrincipal principal,
            @RequestParam(name = "wordbookId") Long wordbookId) {
        Long userId = principal.getUserId();
        return ApiResponse.ok(studySummaryService.getSummary(userId, wordbookId));
    }

}
