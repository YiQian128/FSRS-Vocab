package com.zkx.fsrsvocab.modules.study.service;

import com.zkx.fsrsvocab.modules.study.dto.HeatmapPointResp;
import com.zkx.fsrsvocab.modules.study.dto.TodayStatsResp;

import java.util.List;

/**
 * StatsService：应用基础组件。
 * <p>
 * 源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/service/StatsService.java`
 */

public interface StatsService {

    TodayStatsResp getTodayStats(Long userId);

    List<HeatmapPointResp> getHeatmap(Long userId, int days);

    List<HeatmapPointResp> getHeatmapByYear(Long userId, int year);

    List<Integer> getAvailableYears(Long userId);
}
