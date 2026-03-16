package com.zkx.fsrsvocab.modules.study.service;

import com.zkx.fsrsvocab.modules.study.dto.StudyGroupResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyGradeResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyNextResp;
/**
 * StudyService：应用基础组件。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/service/StudyService.java`
 */


public interface StudyService {


    StudyGroupResp getCurrentGroup(Long userId);

    /** 按类型获取当前进行中批次（type 为 NEW/REVIEW，可为 null 表示不区分） */
    StudyGroupResp getCurrentGroup(Long userId, String groupType);


    StudyGroupResp startNewGroup(Long userId);


    StudyGroupResp startReviewGroup(Long userId);
    StudyGradeResp submitGrade(Long userId, String requestId, Long wordId, int rating, Integer reviewDurationMs);


    StudyNextResp getNext(Long userId, Long groupId);
}
