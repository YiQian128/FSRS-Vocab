package com.zkx.fsrsvocab.modules.study.service.core;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import com.zkx.fsrsvocab.modules.auth.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.study.dto.StudyGradeResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyGroupResp;
import com.zkx.fsrsvocab.modules.study.entity.ReviewLog;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroup;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroupItem;
import com.zkx.fsrsvocab.modules.study.fsrs.FsrsEngine;
import com.zkx.fsrsvocab.modules.study.fsrs.FsrsSchedulerFactory;
import com.zkx.fsrsvocab.modules.study.mapper.ReviewLogMapper;
import com.zkx.fsrsvocab.modules.study.mapper.StudyGroupItemMapper;
import com.zkx.fsrsvocab.modules.study.mapper.StudyGroupMapper;
import com.zkx.fsrsvocab.modules.study.mapper.UserDailyStatsMapper;
import com.zkx.fsrsvocab.modules.study.service.selector.StudyNextSelector;
import com.zkx.fsrsvocab.modules.words.entity.UserWordState;
import com.zkx.fsrsvocab.modules.words.mapper.UserWordStateMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudyProgressServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long GROUP_ID = 10L;
    private static final Long WORD_ID = 101L;

    @Mock
    private StudyGroupMapper groupMapper;

    @Mock
    private StudyGroupItemMapper itemMapper;

    @Mock
    private UserWordStateMapper userWordStateMapper;

    @Mock
    private UserDailyStatsMapper dailyStatsMapper;

    @Mock
    private ReviewLogMapper reviewLogMapper;

    @Mock
    private UserSettingsService userSettingsService;

    @Mock
    private StudyNextSelector nextSelector;

    @Mock
    private StudyGroupService groupService;

    private StudyProgressService studyProgressService;

    @BeforeEach
    void setUp() {
        studyProgressService = new StudyProgressService(
                groupMapper,
                itemMapper,
                userWordStateMapper,
                dailyStatsMapper,
                reviewLogMapper,
                userSettingsService,
                new FsrsEngine(new FsrsSchedulerFactory()),
                nextSelector,
                groupService,
                new ObjectMapper().registerModule(new JavaTimeModule()));

        lenient().when(reviewLogMapper.selectOne(any())).thenReturn(null);
        lenient().when(reviewLogMapper.insert(any(ReviewLog.class))).thenReturn(1);
        lenient().when(reviewLogMapper.updateById(any(ReviewLog.class))).thenReturn(1);
        lenient().when(groupMapper.updateById(any(StudyGroup.class))).thenReturn(1);
        lenient().when(itemMapper.updateById(any(StudyGroupItem.class))).thenReturn(1);
        lenient().when(dailyStatsMapper.upsertDailyStatsIncrement(anyLong(), any(), anyInt(), anyInt(), anyInt(), anyInt(), anyInt(), anyInt()))
                .thenReturn(1);
    }

    @ParameterizedTest
    @CsvSource({
            "1,LEARNING,PT10M,false",
            "2,LEARNING,PT30M,false",
            "3,REVIEW,P1D,true",
            "4,REVIEW,P3D,true"
    })
    void submitGradeShouldApplyExpectedFallbackScheduleForNewWords(int rating, String expectedStatus,
            String expectedDelay, boolean completed) {
        StudyGroup group = group("NEW", 1);
        StudyGroupItem item = pendingItem();
        StudyGroupResp groupResp = StudyGroupResp.builder().groupId(GROUP_ID).status("IN_PROGRESS").build();

        when(userSettingsService.getOrCreateEntity(USER_ID)).thenReturn(settings(0));
        when(groupService.requireActiveGroupContainingWordForUpdate(USER_ID, WORD_ID)).thenReturn(group);
        when(nextSelector.selectNextWordIdForGuard(eq(USER_ID), eq(group), any(), eq(0))).thenReturn(WORD_ID);
        when(groupService.requirePendingItemForUpdate(GROUP_ID, WORD_ID)).thenReturn(item);
        lenient().when(groupService.buildGroupResp(USER_ID, group)).thenReturn(groupResp);
        lenient().when(itemMapper.countPendingByGroupId(GROUP_ID)).thenReturn(0);
        lenient().when(nextSelector.selectNext(eq(USER_ID), eq(group), any(), eq(0))).thenReturn(null);

        LocalDateTime before = LocalDateTime.now(ZoneOffset.UTC);
        StudyGradeResp resp = studyProgressService.submitGrade(USER_ID, "req-new-" + rating, WORD_ID, rating, 600);
        LocalDateTime after = LocalDateTime.now(ZoneOffset.UTC);

        assertEquals("NEW", resp.getPrevStatus());
        assertEquals(expectedStatus, resp.getNextStatus());
        assertDueBetween(resp.getDueAt(), before.plus(Duration.parse(expectedDelay)), after.plus(Duration.parse(expectedDelay)));

        ArgumentCaptor<StudyGroupItem> itemCaptor = ArgumentCaptor.forClass(StudyGroupItem.class);
        verify(itemMapper).updateById(itemCaptor.capture());
        assertEquals(completed ? "DONE" : "PENDING", itemCaptor.getValue().getItemStatus());

        ArgumentCaptor<UserWordState> stateCaptor = ArgumentCaptor.forClass(UserWordState.class);
        verify(userWordStateMapper).insert(stateCaptor.capture());
        UserWordState insertedState = stateCaptor.getValue();
        assertEquals(expectedStatus, insertedState.getStatus());
        assertEquals(rating, insertedState.getLastGrade());
        assertNotNull(insertedState.getFsrsState());
        if (completed) {
            assertNotNull(insertedState.getLearnedAt());
            assertEquals("FINISHED", group.getStatus());
            assertNull(resp.getGroup());
            verify(groupMapper).updateCompletion(eq(GROUP_ID), eq(1), eq("FINISHED"), any(), any());
        } else {
            assertNull(insertedState.getLearnedAt());
            assertEquals("IN_PROGRESS", group.getStatus());
            assertNotNull(resp.getGroup());
            verify(groupMapper, never()).updateCompletion(anyLong(), anyInt(), any(), any(), any());
        }

        verify(dailyStatsMapper).upsertDailyStatsIncrement(
                eq(USER_ID),
                any(),
                eq(completed ? 1 : 0),
                eq(0),
                eq(rating == 1 ? 1 : 0),
                eq(rating == 2 ? 1 : 0),
                eq(rating == 3 ? 1 : 0),
                eq(rating == 4 ? 1 : 0));
    }

    @ParameterizedTest
    @CsvSource({
            "1,RELEARNING,PT10M,false",
            "2,RELEARNING,PT30M,false",
            "3,REVIEW,P1D,true",
            "4,REVIEW,P3D,true"
    })
    void submitGradeShouldApplyExpectedFallbackScheduleForReviewWords(int rating, String expectedStatus,
            String expectedDelay, boolean completed) {
        StudyGroup group = group("REVIEW", 1);
        StudyGroupItem item = pendingItem();
        UserWordState existingState = new UserWordState();
        existingState.setId(501L);
        existingState.setUserId(USER_ID);
        existingState.setWordId(WORD_ID);
        existingState.setStatus("REVIEW");
        existingState.setLearnedAt(LocalDateTime.of(2026, 3, 10, 8, 0));
        existingState.setFsrsState(new FsrsEngine(new FsrsSchedulerFactory()).newCard().toJson());

        StudyGroupResp groupResp = StudyGroupResp.builder().groupId(GROUP_ID).status("IN_PROGRESS").build();

        when(userSettingsService.getOrCreateEntity(USER_ID)).thenReturn(settings(0));
        when(groupService.requireActiveGroupContainingWordForUpdate(USER_ID, WORD_ID)).thenReturn(group);
        when(nextSelector.selectNextWordIdForGuard(eq(USER_ID), eq(group), any(), eq(0))).thenReturn(WORD_ID);
        when(groupService.requirePendingItemForUpdate(GROUP_ID, WORD_ID)).thenReturn(item);
        when(userWordStateMapper.selectForUpdate(USER_ID, WORD_ID)).thenReturn(existingState);
        lenient().when(groupService.buildGroupResp(USER_ID, group)).thenReturn(groupResp);
        lenient().when(itemMapper.countPendingByGroupId(GROUP_ID)).thenReturn(0);
        lenient().when(nextSelector.selectNext(eq(USER_ID), eq(group), any(), eq(0))).thenReturn(null);

        LocalDateTime before = LocalDateTime.now(ZoneOffset.UTC);
        StudyGradeResp resp = studyProgressService.submitGrade(USER_ID, "req-review-" + rating, WORD_ID, rating, 900);
        LocalDateTime after = LocalDateTime.now(ZoneOffset.UTC);

        assertEquals("REVIEW", resp.getPrevStatus());
        assertEquals(expectedStatus, resp.getNextStatus());
        assertDueBetween(resp.getDueAt(), before.plus(Duration.parse(expectedDelay)), after.plus(Duration.parse(expectedDelay)));

        ArgumentCaptor<StudyGroupItem> itemCaptor = ArgumentCaptor.forClass(StudyGroupItem.class);
        verify(itemMapper).updateById(itemCaptor.capture());
        assertEquals(completed ? "DONE" : "PENDING", itemCaptor.getValue().getItemStatus());

        ArgumentCaptor<UserWordState> stateCaptor = ArgumentCaptor.forClass(UserWordState.class);
        verify(userWordStateMapper).updateById(stateCaptor.capture());
        UserWordState updatedState = stateCaptor.getValue();
        assertEquals(expectedStatus, updatedState.getStatus());
        assertEquals(rating, updatedState.getLastGrade());
        assertNotNull(updatedState.getFsrsState());
        assertEquals(existingState.getLearnedAt(), updatedState.getLearnedAt());

        if (completed) {
            assertEquals("FINISHED", group.getStatus());
            assertNull(resp.getGroup());
            verify(groupMapper).updateCompletion(eq(GROUP_ID), eq(1), eq("FINISHED"), any(), any());
        } else {
            assertEquals("IN_PROGRESS", group.getStatus());
            assertNotNull(resp.getGroup());
            verify(groupMapper, never()).updateCompletion(anyLong(), anyInt(), any(), any(), any());
        }

        verify(dailyStatsMapper).upsertDailyStatsIncrement(
                eq(USER_ID),
                any(),
                eq(0),
                eq(completed ? 1 : 0),
                eq(rating == 1 ? 1 : 0),
                eq(rating == 2 ? 1 : 0),
                eq(rating == 3 ? 1 : 0),
                eq(rating == 4 ? 1 : 0));
    }

    @Test
    void submitGradeShouldRejectWhenClientGradesWrongWord() {
        StudyGroup group = group("NEW", 2);

        when(userSettingsService.getOrCreateEntity(USER_ID)).thenReturn(settings(0));
        when(groupService.requireActiveGroupContainingWordForUpdate(USER_ID, WORD_ID)).thenReturn(group);
        when(nextSelector.selectNextWordIdForGuard(eq(USER_ID), eq(group), any(), eq(0))).thenReturn(999L);

        BizException exception = assertThrows(BizException.class,
                () -> studyProgressService.submitGrade(USER_ID, "req-mismatch", WORD_ID, 3, null));

        assertEquals(ErrorCode.STUDY_NEXT_ITEM_MISMATCH, exception.getErrorCode());
        verify(reviewLogMapper, never()).insert(any(ReviewLog.class));
        verify(userWordStateMapper, never()).insert(any(UserWordState.class));
        verify(userWordStateMapper, never()).updateById(any(UserWordState.class));
    }

    @Test
    void submitGradeShouldReplayAndSelfHealOutdatedIdempotentResponse() {
        ReviewLog replay = new ReviewLog();
        replay.setId(901L);
        replay.setUserId(USER_ID);
        replay.setWordId(WORD_ID);
        replay.setRating(3);
        replay.setPrevStatus("LEARNING");
        replay.setNextStatus("REVIEW");
        replay.setDueAtUtc(LocalDateTime.of(2026, 3, 15, 8, 0));
        replay.setResponseJson("{\"stale\":true}");
        when(reviewLogMapper.selectOne(any())).thenReturn(replay);
        when(userSettingsService.getOrCreateEntity(USER_ID)).thenReturn(settings(1));
        lenient().when(reviewLogMapper.updateResponseJsonAndUpdatedAt(eq(901L), any(), any())).thenReturn(1);

        StudyGradeResp resp = studyProgressService.submitGrade(USER_ID, "req-replay", WORD_ID, 3, null);

        assertEquals(WORD_ID, resp.getWordId());
        assertEquals("LEARNING", resp.getPrevStatus());
        assertEquals("REVIEW", resp.getNextStatus());
        assertEquals(LocalDateTime.of(2026, 3, 15, 8, 0), resp.getDueAt());
        verify(reviewLogMapper).updateResponseJsonAndUpdatedAt(eq(901L), any(), any());
        verify(groupService, never()).requireActiveGroupContainingWordForUpdate(anyLong(), anyLong());
    }

    @Test
    void submitGradeShouldReportRequestInProgressWhenReplayLogHasNoResponseJson() {
        ReviewLog inFlight = new ReviewLog();
        inFlight.setUserId(USER_ID);
        inFlight.setRequestId("req-in-flight");
        inFlight.setResponseJson(null);
        when(reviewLogMapper.selectOne(any())).thenReturn(inFlight);

        BizException exception = assertThrows(BizException.class,
                () -> studyProgressService.submitGrade(USER_ID, "req-in-flight", WORD_ID, 3, null));

        assertEquals(ErrorCode.REQUEST_IN_PROGRESS, exception.getErrorCode());
        verify(groupService, never()).requireActiveGroupContainingWordForUpdate(anyLong(), anyLong());
    }

    private UserSettings settings(int fsrsEnabled) {
        UserSettings settings = new UserSettings();
        settings.setUserId(USER_ID);
        settings.setFsrsEnabled(fsrsEnabled);
        settings.setLearnAheadMinutes(0);
        settings.setTimezoneId("UTC");
        settings.setDayStartHour(4);
        settings.setLearningSteps("10m,30m");
        settings.setRelearningSteps("10m");
        return settings;
    }

    private StudyGroup group(String groupType, int totalCount) {
        StudyGroup group = new StudyGroup();
        group.setId(GROUP_ID);
        group.setUserId(USER_ID);
        group.setWordbookId(1L);
        group.setGroupType(groupType);
        group.setStatus("IN_PROGRESS");
        group.setTotalCount(totalCount);
        group.setDoneCount(0);
        return group;
    }

    private StudyGroupItem pendingItem() {
        StudyGroupItem item = new StudyGroupItem();
        item.setId(801L);
        item.setGroupId(GROUP_ID);
        item.setUserId(USER_ID);
        item.setWordId(WORD_ID);
        item.setItemStatus("PENDING");
        return item;
    }

    private void assertDueBetween(LocalDateTime actual, LocalDateTime minInclusive, LocalDateTime maxInclusive) {
        assertNotNull(actual);
        assertTrue(!actual.isBefore(minInclusive), "dueAt is earlier than expected window");
        assertTrue(!actual.isAfter(maxInclusive), "dueAt is later than expected window");
    }
}
