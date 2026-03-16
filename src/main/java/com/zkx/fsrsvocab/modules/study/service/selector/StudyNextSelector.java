package com.zkx.fsrsvocab.modules.study.service.selector;

import com.zkx.fsrsvocab.modules.study.dto.StudyGroupItemResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyNextResp;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroup;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupType;
import com.zkx.fsrsvocab.modules.study.mapper.StudyQueryMapper;
import com.zkx.fsrsvocab.modules.study.mapper.row.StudyGroupItemWordRow;
import com.zkx.fsrsvocab.modules.words.enums.UserWordStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
/**
 * StudyNextSelector：学习批次内“下一题”选择器（M4 核心队列策略）。
 * <p>
 * 选择优先级（从高到低）：
 * <ol>
 *   <li>同批次内 LEARNING/RELEARNING 且 due_at <= now 的条目（必须先完成学习步）。</li>
 *   <li>同批次内尚未评分（reviewed_at IS NULL）的条目（新卡/复习卡的首次出题）。</li>
 *   <li>learn-ahead：due_at 在 (now, now + learnAheadMinutes] 内的条目，按最早到期优先。</li>
 *   <li>组内兜底：若仍无，则返回本组内 due_at 最早的 PENDING 条（不要求 due_at<=now），会话内可连续出题、无需等待，对齐 Anki「一组内集中完成」的体验；评分守卫使用同一逻辑，故该卡可立即被评分。</li>
 * </ol>
 * <p>
 * 时间口径：now 参数为 UTC LocalDateTime（由 StudyTime.nowUtc 提供）；FSRS 到期时间以 Instant(UTC) 计算；【展示】接口返回前按 user_settings.timezone_id 转换。
 */


@Component
@RequiredArgsConstructor
public class StudyNextSelector {

    private final StudyQueryMapper queryMapper;

    public StudyNextResp selectNext(Long userId, StudyGroup group, LocalDateTime nowLocal) {

        return selectNext(userId, group, nowLocal, 0);
    }

    public StudyNextResp selectNext(Long userId, StudyGroup group, LocalDateTime nowLocal, int learnAheadMinutes) {
        if (group == null) {
            return null;
        }

        Long groupId = group.getId();
        String groupType = group.getGroupType();

        // 根据批次类型确定状态
        String targetStatus = StudyGroupType.NEW.name().equals(groupType)
                ? UserWordStatus.LEARNING.name()
                : UserWordStatus.RELEARNING.name();

        // 使用统一的选择逻辑
        StudyGroupItemWordRow row = selectNextItemByStatus(groupId, userId, targetStatus, nowLocal, learnAheadMinutes);
        if (row != null) {
            return buildNextResp(group, row, null);
        }

        // 如果没有可用的单词，计算下一个到期时间
        LocalDateTime nextDueAt = queryMapper.selectMinFutureDueInGroupByStatus(
                groupId, userId, targetStatus, nowLocal
        );
        return buildNextResp(group, null, nextDueAt);
    }

    /**
     * 按状态选择下一个待学习的单词
     * <p>
     * 统一的选择逻辑，适用于NEW和REVIEW批次:
     * <ol>
     *   <li>优先选择已到期的LEARNING/RELEARNING状态单词</li>
     *   <li>其次选择未评分的单词</li>
     *   <li>最后考虑learn-ahead范围内的单词</li>
     * </ol>
     *
     * @param groupId 批次ID
     * @param userId 用户ID
     * @param targetStatus 目标状态(LEARNING或RELEARNING)
     * @param nowLocal 当前时间(UTC)
     * @param learnAheadMinutes 提前学习分钟数
     * @return 选中的单词行，如果没有则返回null
     */
    private StudyGroupItemWordRow selectNextItemByStatus(
            Long groupId, Long userId, String targetStatus,
            LocalDateTime nowLocal, int learnAheadMinutes) {

        // 1. 优先选择已到期的单词
        StudyGroupItemWordRow row = queryMapper.selectNextDuePendingItemInGroupByStatus(
                groupId, userId, targetStatus, nowLocal
        );
        if (row != null) {
            return row;
        }

        // 2. 选择未评分的单词
        row = queryMapper.selectNextUnreviewedPendingItemWithWord(groupId);
        if (row != null) {
            return row;
        }

        // 3. 考虑learn-ahead范围内的单词
        if (learnAheadMinutes > 0) {
            LocalDateTime nextDueAt = queryMapper.selectMinFutureDueInGroupByStatus(
                    groupId, userId, targetStatus, nowLocal
            );
            if (nextDueAt != null) {
                LocalDateTime cutoffLocal = nowLocal.plusMinutes(learnAheadMinutes);
                if (!nextDueAt.isAfter(cutoffLocal)) {
                    return queryMapper.selectNextFuturePendingItemInGroupByStatusWithinCutoff(
                            groupId, userId, targetStatus, nowLocal, cutoffLocal
                    );
                }
            }
        }

        // 4. 组内兜底：本组还有 PENDING 且有待到期时间则返回最早到期的一条（允许本次会话内提前学，避免长时间干等）
        row = queryMapper.selectSoonestPendingItemInGroupByStatus(groupId, userId, targetStatus);
        return row;
    }

    public Long selectNextWordIdForGuard(Long userId, StudyGroup group, LocalDateTime nowLocal) {

        return selectNextWordIdForGuard(userId, group, nowLocal, 0);
    }

    public Long selectNextWordIdForGuard(Long userId, StudyGroup group, LocalDateTime nowLocal, int learnAheadMinutes) {
        if (group == null) {
            return null;
        }

        Long groupId = group.getId();
        String groupType = group.getGroupType();

        // 根据批次类型确定状态
        String targetStatus = StudyGroupType.NEW.name().equals(groupType)
                ? UserWordStatus.LEARNING.name()
                : UserWordStatus.RELEARNING.name();

        // 使用统一的选择逻辑
        return selectNextWordIdByStatus(groupId, userId, targetStatus, nowLocal, learnAheadMinutes);
    }

    /**
     * 按状态选择下一个待学习的单词ID（用于守卫检查）
     * <p>
     * 统一的选择逻辑，适用于NEW和REVIEW批次:
     * <ol>
     *   <li>优先选择已到期的LEARNING/RELEARNING状态单词</li>
     *   <li>其次选择未评分的单词</li>
     *   <li>最后考虑learn-ahead范围内的单词</li>
     * </ol>
     *
     * @param groupId 批次ID
     * @param userId 用户ID
     * @param targetStatus 目标状态(LEARNING或RELEARNING)
     * @param nowLocal 当前时间(UTC)
     * @param learnAheadMinutes 提前学习分钟数
     * @return 选中的单词ID，如果没有则返回null
     */
    private Long selectNextWordIdByStatus(
            Long groupId, Long userId, String targetStatus,
            LocalDateTime nowLocal, int learnAheadMinutes) {

        // 1. 优先选择已到期的单词
        Long wid = queryMapper.selectNextDuePendingWordIdInGroupByStatus(
                groupId, userId, targetStatus, nowLocal
        );
        if (wid != null) {
            return wid;
        }

        // 2. 选择未评分的单词
        wid = queryMapper.selectNextUnreviewedPendingWordIdInGroup(groupId);
        if (wid != null) {
            return wid;
        }

        // 3. 考虑learn-ahead范围内的单词
        if (learnAheadMinutes > 0) {
            LocalDateTime cutoffLocal = nowLocal.plusMinutes(learnAheadMinutes);
            wid = queryMapper.selectNextFuturePendingWordIdInGroupByStatusWithinCutoff(
                    groupId, userId, targetStatus, nowLocal, cutoffLocal
            );
            if (wid != null) {
                return wid;
            }
        }

        // 4. 组内兜底：与 selectNextItemByStatus 一致，返回本组最早到期的 wordId
        wid = queryMapper.selectSoonestPendingWordIdInGroupByStatus(groupId, userId, targetStatus);
        return wid;
    }

    private StudyNextResp buildNextResp(StudyGroup group, StudyGroupItemWordRow row, LocalDateTime nextDueAt) {
        return new StudyNextResp(
                group.getId(),
                group.getGroupType(),
                group.getStatus(),
                group.getTotalCount(),
                group.getDoneCount(),
                row == null ? null : toItemResp(row),
                nextDueAt
        );
    }

    private StudyGroupItemResp toItemResp(StudyGroupItemWordRow r) {
        return new StudyGroupItemResp(
                r.getWordId(),
                r.getOrderNo(),
                r.getItemStatus(),
                r.getWord(),
                r.getPhoneticUk(),
                r.getPhoneticUs(),
                r.getCoreMeaning()
        );
    }
}
