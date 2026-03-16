package com.zkx.fsrsvocab.modules.study.service;

import com.zkx.fsrsvocab.modules.auth.dto.UserSettingsResp;
import com.zkx.fsrsvocab.modules.auth.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.study.dto.StudySummaryResp;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroup;
import com.zkx.fsrsvocab.modules.study.mapper.StudyQueryMapper;
import com.zkx.fsrsvocab.modules.study.service.core.StudyGroupService;
import com.zkx.fsrsvocab.modules.study.service.impl.StudySummaryServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudySummaryServiceImplTest {

    @Mock
    private UserSettingsService userSettingsService;

    @Mock
    private StudyGroupService studyGroupService;

    @Mock
    private StudyQueryMapper studyQueryMapper;

    @InjectMocks
    private StudySummaryServiceImpl studySummaryService;

    @Test
    void getSummaryShouldIgnoreActiveGroupFromAnotherWordbook() {
        when(userSettingsService.get(1L)).thenReturn(settings(1L, "UTC"));

        StudyGroup activeGroup = new StudyGroup();
        activeGroup.setId(100L);
        activeGroup.setUserId(1L);
        activeGroup.setWordbookId(1L);
        activeGroup.setGroupType("NEW");
        when(studyGroupService.findActiveGroup(1L)).thenReturn(activeGroup);

        LocalDateTime nextDueAt = LocalDateTime.of(2026, 3, 20, 9, 0);
        when(studyQueryMapper.countDueReviewWords(eq(1L), eq(2L), eq("REVIEW"), any())).thenReturn(4L);
        when(studyQueryMapper.countNewAvailableWords(1L, 2L)).thenReturn(9);
        when(studyQueryMapper.selectNextDueAt(eq(1L), eq(2L), any())).thenReturn(nextDueAt);

        StudySummaryResp summary = studySummaryService.getSummary(1L, 2L);

        assertFalse(summary.getHasActiveGroup());
        assertNull(summary.getActiveGroupType());
        assertEquals(nextDueAt, summary.getNextDueAt());
        verify(studyQueryMapper, never()).selectNextGroupItemDueAt(any(), any());
    }

    @Test
    void getSummaryShouldUseActiveGroupWhenWordbookMatches() {
        when(userSettingsService.get(1L)).thenReturn(settings(1L, "UTC"));

        StudyGroup activeGroup = new StudyGroup();
        activeGroup.setId(100L);
        activeGroup.setUserId(1L);
        activeGroup.setWordbookId(1L);
        activeGroup.setGroupType("REVIEW");
        when(studyGroupService.findActiveGroup(1L)).thenReturn(activeGroup);

        LocalDateTime nextGroupDueAt = LocalDateTime.of(2026, 3, 21, 8, 30);
        when(studyQueryMapper.countDueReviewWords(eq(1L), eq(1L), eq("REVIEW"), any())).thenReturn(2L);
        when(studyQueryMapper.countNewAvailableWords(1L, 1L)).thenReturn(6);
        when(studyQueryMapper.selectNextGroupItemDueAt(eq(100L), any())).thenReturn(nextGroupDueAt);

        StudySummaryResp summary = studySummaryService.getSummary(1L, 1L);

        assertTrue(summary.getHasActiveGroup());
        assertEquals("REVIEW", summary.getActiveGroupType());
        assertEquals(nextGroupDueAt, summary.getNextDueAt());
        verify(studyQueryMapper, never()).selectNextDueAt(eq(1L), eq(1L), any());
    }

    private UserSettingsResp settings(Long currentWordbookId, String timezoneId) {
        return new UserSettingsResp(
                currentWordbookId,
                20,
                "US",
                0,
                "CARD",
                50,
                "ALL",
                0,
                0,
                0,
                20,
                timezoneId,
                4,
                "STEP",
                3,
                1,
                new BigDecimal("0.90"),
                3650,
                1,
                "10m,30m",
                "10m");
    }
}
