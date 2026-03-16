package com.zkx.fsrsvocab.modules.study.controller;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import com.zkx.fsrsvocab.config.security.jwt.JwtUserPrincipal;
import com.zkx.fsrsvocab.modules.study.dto.HeatmapPointResp;
import com.zkx.fsrsvocab.modules.study.dto.TodayStatsResp;
import com.zkx.fsrsvocab.modules.study.service.StatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 学习统计控制器
 * <p>
 * 提供学习数据统计和可视化接口,包括今日统计和热力图数据
 */
@Tag(name = "stats-controller", description = "学习数据统计和可视化接口")
@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    @Operation(summary = "获取今日学习统计", description = "返回用户今日的学习数据统计。\n\n" +
            "**返回数据**:\n" +
            "- newCount: 今日新学单词数\n" +
            "- reviewCount: 今日复习单词数\n" +
            "- againCount: 评分为 Again 的次数（完全不记得）\n" +
            "- hardCount: 评分为 Hard 的次数（记得困难）\n" +
            "- goodCount: 评分为 Good 的次数（记得良好）\n" +
            "- easyCount: 评分为 Easy 的次数（记得轻松）\n" +
            "- totalCount: 总学习次数（新学 + 复习）\n\n" +
            "**权限要求**: 需要 JWT 认证\n\n" +
            "**统计规则**:\n" +
            "- 统计数据基于用户时区的当天\n" +
            "- 会根据用户设置的 day_start_hour 计算业务日\n" +
            "- 例如: day_start_hour=4 表示凌晨 4 点作为新一天的开始\n\n" +
            "**使用场景**:\n" +
            "- 今日学习统计页面\n" +
            "- 学习进度展示\n" +
            "- 学习报告生成\n\n" +
            "**注意**: 统计数据实时计算，反映用户最新的学习情况")
    @GetMapping("/today")
    public ApiResponse<TodayStatsResp> today(@AuthenticationPrincipal JwtUserPrincipal principal) {
        Long userId = principal.getUserId();
        return ApiResponse.ok(statsService.getTodayStats(userId));
    }

    @Operation(summary = "获取学习热力图数据", description = "返回指定天数内每天的学习数据，用于前端展示热力图。\n\n" +
            "**请求参数**:\n" +
            "- days: 查询天数（可选，默认 365 天，最大支持 730 天）\n\n" +
            "**返回数据**:\n" +
            "- 数据点列表，每个数据点包含:\n" +
            "  - date: 日期（格式: YYYY-MM-DD）\n" +
            "  - count: 当天学习的单词总数（新学 + 复习）\n" +
            "- 数据按日期升序排列\n" +
            "- 没有学习记录的日期不会返回（前端需要补 0）\n\n" +
            "**权限要求**: 需要 JWT 认证\n\n" +
            "**使用场景**:\n" +
            "- 展示用户的学习连续性和活跃度\n" +
            "- 类似 GitHub 的贡献热力图\n" +
            "- 学习习惯分析\n" +
            "- 激励用户保持学习连续性\n\n" +
            "**前端处理建议**:\n" +
            "- 将返回的数据点映射到日历格子中\n" +
            "- 没有数据的日期显示为 0 或空白\n" +
            "- 根据 count 值设置不同的颜色深度\n\n" +
            "**性能说明**: \n" +
            "- 数据已优化，查询 365 天的数据响应速度快\n" +
            "- 建议前端缓存数据，避免频繁请求")
    @GetMapping("/heatmap")
    public ApiResponse<List<HeatmapPointResp>> heatmap(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @Parameter(description = "查询天数，默认365天，最大支持730天") @RequestParam(required = false) Integer days,
            @Parameter(description = "查询指定年份（如 2024），若指定则忽略 days") @RequestParam(required = false) Integer year) {
        Long userId = principal.getUserId();
        if (year != null) {
            return ApiResponse.ok(statsService.getHeatmapByYear(userId, year));
        }
        int d = (days == null) ? 365 : days;
        return ApiResponse.ok(statsService.getHeatmap(userId, d));
    }

    @Operation(summary = "获取有学习记录的年份列表", description = "返回用户有统计数据的年份列表（降序或升序）。")
    @GetMapping("/years")
    public ApiResponse<List<Integer>> getAvailableYears(@AuthenticationPrincipal JwtUserPrincipal principal) {
        return ApiResponse.ok(statsService.getAvailableYears(principal.getUserId()));
    }
}
