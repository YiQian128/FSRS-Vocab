package com.zkx.fsrsvocab.modules.study.service.selector;

import com.zkx.fsrsvocab.modules.study.dto.StudyNextResp;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroup;
import com.zkx.fsrsvocab.modules.study.mapper.StudyQueryMapper;
import com.zkx.fsrsvocab.modules.study.mapper.row.StudyGroupItemWordRow;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudyNextSelectorTest {

    @Mock
    private StudyQueryMapper queryMapper;

    @InjectMocks
    private StudyNextSelector selector;

    @Test
    void selectNextShouldPreferDueLearningStep() {
        StudyGroup group = group(10L, "NEW");
        LocalDateTime now = LocalDateTime.of(2026, 3, 14, 10, 0);
        StudyGroupItemWordRow dueRow = row(101L, "consider");
        when(queryMapper.selectNextDuePendingItemInGroupByStatus(10L, 1L, "LEARNING", now)).thenReturn(dueRow);

        StudyNextResp resp = selector.selectNext(1L, group, now, 20);

        assertEquals(101L, resp.getNextItem().getWordId());
        assertEquals("consider", resp.getNextItem().getWord());
        assertNull(resp.getNextDueAt());
        verify(queryMapper, never()).selectNextUnreviewedPendingItemWithWord(any());
    }

    @Test
    void selectNextShouldReturnUnreviewedReviewItemBeforeFutureRelearningStep() {
        StudyGroup group = group(10L, "REVIEW");
        LocalDateTime now = LocalDateTime.of(2026, 3, 14, 10, 0);
        StudyGroupItemWordRow unreviewedRow = row(202L, "balance");
        when(queryMapper.selectNextDuePendingItemInGroupByStatus(10L, 1L, "RELEARNING", now)).thenReturn(null);
        when(queryMapper.selectNextUnreviewedPendingItemWithWord(10L)).thenReturn(unreviewedRow);

        StudyNextResp resp = selector.selectNext(1L, group, now, 20);

        assertEquals(202L, resp.getNextItem().getWordId());
        assertEquals("balance", resp.getNextItem().getWord());
        verify(queryMapper, never()).selectMinFutureDueInGroupByStatus(any(), any(), any(), any());
    }

    @Test
    void selectNextShouldUseLearnAheadWindowWhenNextStepIsCloseEnough() {
        StudyGroup group = group(10L, "REVIEW");
        LocalDateTime now = LocalDateTime.of(2026, 3, 14, 10, 0);
        LocalDateTime nextDueAt = now.plusMinutes(8);
        StudyGroupItemWordRow futureRow = row(303L, "adapt");
        when(queryMapper.selectNextDuePendingItemInGroupByStatus(10L, 1L, "RELEARNING", now)).thenReturn(null);
        when(queryMapper.selectNextUnreviewedPendingItemWithWord(10L)).thenReturn(null);
        when(queryMapper.selectMinFutureDueInGroupByStatus(10L, 1L, "RELEARNING", now)).thenReturn(nextDueAt);
        when(queryMapper.selectNextFuturePendingItemInGroupByStatusWithinCutoff(10L, 1L, "RELEARNING", now, now.plusMinutes(10)))
                .thenReturn(futureRow);

        StudyNextResp resp = selector.selectNext(1L, group, now, 10);

        assertEquals(303L, resp.getNextItem().getWordId());
        assertEquals("adapt", resp.getNextItem().getWord());
        verify(queryMapper, never()).selectSoonestPendingItemInGroupByStatus(any(), any(), any());
    }

    @Test
    void selectNextShouldFallbackToSoonestPendingWhenFutureStepIsOutsideLearnAheadWindow() {
        StudyGroup group = group(10L, "NEW");
        LocalDateTime now = LocalDateTime.of(2026, 3, 14, 10, 0);
        StudyGroupItemWordRow fallbackRow = row(404L, "shift");
        when(queryMapper.selectNextDuePendingItemInGroupByStatus(10L, 1L, "LEARNING", now)).thenReturn(null);
        when(queryMapper.selectNextUnreviewedPendingItemWithWord(10L)).thenReturn(null);
        when(queryMapper.selectMinFutureDueInGroupByStatus(10L, 1L, "LEARNING", now)).thenReturn(now.plusMinutes(30));
        when(queryMapper.selectSoonestPendingItemInGroupByStatus(10L, 1L, "LEARNING")).thenReturn(fallbackRow);

        StudyNextResp resp = selector.selectNext(1L, group, now, 10);

        assertEquals(404L, resp.getNextItem().getWordId());
        assertEquals("shift", resp.getNextItem().getWord());
        verify(queryMapper, never()).selectNextFuturePendingItemInGroupByStatusWithinCutoff(any(), any(), any(), any(), any());
    }

    private StudyGroup group(Long id, String type) {
        StudyGroup group = new StudyGroup();
        group.setId(id);
        group.setGroupType(type);
        group.setStatus("IN_PROGRESS");
        group.setTotalCount(3);
        group.setDoneCount(1);
        return group;
    }

    private StudyGroupItemWordRow row(Long wordId, String word) {
        StudyGroupItemWordRow row = new StudyGroupItemWordRow();
        row.setWordId(wordId);
        row.setWord(word);
        row.setOrderNo(1);
        row.setItemStatus("PENDING");
        return row;
    }
}
