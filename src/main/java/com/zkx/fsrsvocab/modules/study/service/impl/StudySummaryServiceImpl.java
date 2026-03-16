package com.zkx.fsrsvocab.modules.study.service.impl;

import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.dto.UserSettingsResp;
import com.zkx.fsrsvocab.modules.auth.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.study.dto.StudySummaryResp;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroup;
import com.zkx.fsrsvocab.modules.study.mapper.StudyQueryMapper;
import com.zkx.fsrsvocab.modules.study.service.StudySummaryService;
import com.zkx.fsrsvocab.modules.study.service.core.StudyGroupService;
import com.zkx.fsrsvocab.modules.study.util.StudyTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * StudySummaryServiceImpl：学习首页 summary 汇总（M4）。
 * <p>
 * 输出内容：
 * <ul>
 * <li>当前是否存在进行中批次（active_group）。</li>
 * <li>due_count：到期可复习数量（status=REVIEW 且 due_at<=now）。</li>
 * <li>new_available_count：当前词书可新学数量（status IS NULL 或 NEW）。</li>
 * <li>next_due_at：下一张卡的到期时间（用于倒计时/提醒）。</li>
 * </ul>
 * <p>
 * 说明：统计口径以 user_settings.current_wordbook_id 作为上下文；时间口径以 StudyTime 为准。
 */

@Service
@RequiredArgsConstructor
public class StudySummaryServiceImpl implements StudySummaryService {

    private final UserSettingsService userSettingsService;
    private final StudyGroupService studyGroupService;
    private final StudyQueryMapper studyQueryMapper;

    /**
     * getSummary：执行业务操作（study）。
     */

    @Override
    public StudySummaryResp getSummary(Long userId, Long wordbookIdParam) {
        UserSettingsResp settings = userSettingsService.get(userId);
        ZoneId userZone = StudyTime.parseUserZoneOrDefault(settings.getTimezoneId());
        Long wordbookId = (wordbookIdParam != null ? wordbookIdParam : settings.getCurrentWordbookId());
        if (wordbookId == null) {
            throw BizException.of(ErrorCode.WORDBOOK_NOT_FOUND);
        }

        LocalDateTime now = StudyTime.nowUtc();

        StudyGroup activeGroup = studyGroupService.findActiveGroup(userId);
        Long activeGroupId = activeGroup != null && wordbookId.equals(activeGroup.getWordbookId())
                ? activeGroup.getId()
                : null;
        boolean hasActiveGroup = activeGroupId != null;

        Long dueCountL = studyQueryMapper.countDueReviewWords(userId, wordbookId, "REVIEW", now);
        int dueCount = dueCountL == null ? 0 : dueCountL.intValue();
        int newAvailableCount = studyQueryMapper.countNewAvailableWords(userId, wordbookId);

        LocalDateTime nextDueAt;
        if (hasActiveGroup) {
            nextDueAt = studyQueryMapper.selectNextGroupItemDueAt(activeGroupId, now);
        } else {
            nextDueAt = studyQueryMapper.selectNextDueAt(userId, wordbookId, now);
        }

        LocalDateTime nextDueAtView = StudyTime.toUserLocalFromUtcLdt(nextDueAt, userZone);

        return StudySummaryResp.builder()
                .dueCount(dueCount)
                .newAvailableCount(newAvailableCount)
                .hasActiveGroup(hasActiveGroup)
                .nextDueAt(nextDueAtView)
                .activeGroupType(hasActiveGroup && activeGroup != null ? activeGroup.getGroupType() : null)
                .build();
    }
}
