package com.zkx.fsrsvocab.modules.study.service.impl;

import com.zkx.fsrsvocab.modules.study.dto.StudyGradeResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyGroupResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyNextResp;
import com.zkx.fsrsvocab.modules.study.service.StudyService;
import com.zkx.fsrsvocab.modules.study.service.core.StudyGroupService;
import com.zkx.fsrsvocab.modules.study.service.core.StudyProgressService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
/**
 * 学习服务实现类
 * <p>
 * 负责学习模块的核心业务逻辑,包括学习批次管理、学习进度跟踪和评分提交等功能。
 * 该类作为门面层,协调StudyGroupService和StudyProgressService完成具体业务。
 */
@Service
@RequiredArgsConstructor
public class StudyServiceImpl implements StudyService {

    private final StudyGroupService groupService;
    private final StudyProgressService progressService;

    /**
     * 获取当前活跃的学习批次
     * <p>
     * 查询用户当前正在进行的学习批次信息,包括批次类型、进度和单词列表
     *
     * @param userId 用户ID
     * @return 学习批次信息,如果没有活跃批次则返回null
     */
    @Override
    public StudyGroupResp getCurrentGroup(Long userId) {
        return groupService.getCurrentGroup(userId);
    }

    @Override
    public StudyGroupResp getCurrentGroup(Long userId, String groupType) {
        return groupService.getCurrentGroup(userId, groupType);
    }

    /**
     * 开始新词学习批次
     * <p>
     * 创建一个新的学习批次,从词书中选取未学习的单词。
     * 批次大小由用户设置中的newCardsPerDay控制。
     *
     * @param userId 用户ID
     * @return 新创建的学习批次信息
     */
    @Override
    public StudyGroupResp startNewGroup(Long userId) {
        return groupService.startNewGroup(userId);
    }

    /**
     * 开始复习批次
     * <p>
     * 创建一个复习批次,选取到期需要复习的单词。
     * 使用FSRS算法计算的due时间来确定复习优先级。
     *
     * @param userId 用户ID
     * @return 新创建的复习批次信息
     */
    @Override
    public StudyGroupResp startReviewGroup(Long userId) {
        return groupService.startReviewGroup(userId);
    }
    /**
     * 提交学习评分
     * <p>
     * 记录用户对单词的学习评分(1-4分),更新FSRS状态并计算下次复习时间。
     * 该操作会创建复习日志并更新用户每日统计数据。
     *
     * @param userId 用户ID
     * @param requestId 请求ID,用于幂等性控制
     * @param wordId 单词ID
     * @param rating 评分(1=Again, 2=Hard, 3=Good, 4=Easy)
     * @param reviewDurationMs 复习耗时(毫秒)
     * @return 评分结果,包括更新后的FSRS状态和下次复习时间
     */
    @Override
    public StudyGradeResp submitGrade(Long userId, String requestId, Long wordId, int rating, Integer reviewDurationMs) {
        return progressService.submitGrade(userId, requestId, wordId, rating, reviewDurationMs);
    }

    /**
     * 获取批次中的下一个单词
     * <p>
     * 从指定学习批次中获取下一个待学习的单词,用于前端展示
     *
     * @param userId 用户ID
     * @param groupId 学习批次ID
     * @return 下一个单词信息,如果批次已完成则返回null
     */
    @Override
    public StudyNextResp getNext(Long userId, Long groupId) {
        return groupService.getNext(userId, groupId);
    }
}
