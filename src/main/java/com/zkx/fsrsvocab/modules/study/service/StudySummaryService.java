package com.zkx.fsrsvocab.modules.study.service;

import com.zkx.fsrsvocab.modules.study.dto.StudySummaryResp;
/**
 * StudySummaryService：应用基础组件。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/service/StudySummaryService.java`
 */


public interface StudySummaryService {

    StudySummaryResp getSummary(Long userId, Long wordbookId);


    default StudySummaryResp getSummary(Long userId) {
        return getSummary(userId, null);
    }
}
