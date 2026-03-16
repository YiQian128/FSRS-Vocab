package com.zkx.fsrsvocab.modules.auth.service;

import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.dto.UpdateUserSettingsReq;
import com.zkx.fsrsvocab.modules.auth.dto.UserSettingsResp;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import com.zkx.fsrsvocab.modules.auth.mapper.UserSettingsMapper;
import com.zkx.fsrsvocab.modules.auth.service.impl.UserSettingsServiceImpl;
import com.zkx.fsrsvocab.modules.study.service.StudyGroupGuard;
import com.zkx.fsrsvocab.modules.wordbook.entity.Wordbook;
import com.zkx.fsrsvocab.modules.wordbook.mapper.WordbookMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserSettingsServiceImplTest {

    @Mock
    private UserSettingsMapper settingsMapper;

    @Mock
    private WordbookMapper wordbookMapper;

    @Mock
    private StudyGroupGuard studyGroupGuard;

    @InjectMocks
    private UserSettingsServiceImpl userSettingsService;

    private UserSettings settings;
    private Wordbook defaultWordbook;

    @BeforeEach
    void setUp() {
        settings = new UserSettings();
        settings.setId(11L);
        settings.setUserId(1L);
        settings.setCurrentWordbookId(1L);
        settings.setGroupSize(20);
        settings.setVoicePreference("US");
        settings.setAutoPlayAudio(0);
        settings.setLearnMode("CARD");
        settings.setListPageSize(50);
        settings.setListDefaultView("ALL");
        settings.setListHideWordDefault(0);
        settings.setListHideMeaningDefault(0);
        settings.setAllowSkipReview(0);
        settings.setLearnAheadMinutes(20);
        settings.setTimezoneId("Asia/Shanghai");
        settings.setDayStartHour(4);
        settings.setA4DisplayMode("STEP");
        settings.setA4PopupSeconds(3);
        settings.setFsrsEnabled(1);
        settings.setFsrsDesiredRetention(new BigDecimal("0.90"));
        settings.setFsrsMaxIntervalDays(3650);
        settings.setFsrsFuzzEnabled(1);
        settings.setLearningSteps("10m,30m");
        settings.setRelearningSteps("10m");

        defaultWordbook = new Wordbook();
        defaultWordbook.setId(1L);

        lenient().when(settingsMapper.selectOne(any())).thenReturn(settings);
        lenient().when(settingsMapper.updateById(any(UserSettings.class))).thenReturn(1);
        lenient().when(settingsMapper.selectById(settings.getId())).thenAnswer(invocation -> settings);
        lenient().when(wordbookMapper.selectById(1L)).thenReturn(defaultWordbook);
    }

    @Test
    void updateShouldAbortActiveGroupsWhenWordbookChanges() {
        when(studyGroupGuard.hasInProgressGroup(1L)).thenReturn(true);
        Wordbook target = new Wordbook();
        target.setId(2L);
        when(wordbookMapper.selectById(2L)).thenReturn(target);

        UpdateUserSettingsReq req = new UpdateUserSettingsReq();
        req.setCurrentWordbookId(2L);

        UserSettingsResp resp = userSettingsService.update(1L, req);

        assertEquals(2L, resp.getCurrentWordbookId());
        verify(studyGroupGuard).abortInProgressGroups(eq(1L), any(LocalDateTime.class));
    }

    @Test
    void updateShouldAbortActiveGroupsWhenFsrsPolicyChanges() {
        when(studyGroupGuard.hasInProgressGroup(1L)).thenReturn(true);

        UpdateUserSettingsReq req = new UpdateUserSettingsReq();
        req.setFsrsDesiredRetention(0.92d);

        UserSettingsResp resp = userSettingsService.update(1L, req);

        assertEquals(0.92d, resp.getFsrsDesiredRetention().doubleValue(), 0.000001d);
        verify(studyGroupGuard).abortInProgressGroups(eq(1L), any(LocalDateTime.class));
    }

    @Test
    void updateShouldKeepActiveGroupsWhenOnlyDisplaySettingsChange() {
        when(studyGroupGuard.hasInProgressGroup(1L)).thenReturn(true);

        UpdateUserSettingsReq req = new UpdateUserSettingsReq();
        req.setListPageSize(80);

        UserSettingsResp resp = userSettingsService.update(1L, req);

        assertEquals(80, resp.getListPageSize());
        verify(studyGroupGuard, never()).abortInProgressGroups(any(), any(LocalDateTime.class));
    }

    @Test
    void updateShouldKeepActiveGroupsWhenOnlyAutoPlayAudioChanges() {
        when(studyGroupGuard.hasInProgressGroup(1L)).thenReturn(true);

        UpdateUserSettingsReq req = new UpdateUserSettingsReq();
        req.setAutoPlayAudio(1);

        UserSettingsResp resp = userSettingsService.update(1L, req);

        assertEquals(1, resp.getAutoPlayAudio());
        verify(studyGroupGuard, never()).abortInProgressGroups(any(), any(LocalDateTime.class));
    }

    @Test
    void updateShouldAcceptLearningListDefaultViewPassedThroughWebSocket() {
        UpdateUserSettingsReq req = new UpdateUserSettingsReq();
        req.setListDefaultView("learning");

        UserSettingsResp resp = userSettingsService.update(1L, req);

        assertEquals("LEARNING", resp.getListDefaultView());
        verify(settingsMapper).updateById(org.mockito.ArgumentMatchers.<UserSettings>argThat(updated ->
                "LEARNING".equals(updated.getListDefaultView())));
    }

    @Test
    void updateShouldRejectInvalidA4DisplayModePassedThroughWebSocket() {
        UpdateUserSettingsReq req = new UpdateUserSettingsReq();
        req.setA4DisplayMode("carousel");

        BizException exception = assertThrows(BizException.class, () -> userSettingsService.update(1L, req));

        assertEquals(ErrorCode.PARAM_ERROR, exception.getErrorCode());
        verify(settingsMapper, never()).updateById(any(UserSettings.class));
    }

    @Test
    void updateShouldRejectInvalidBinaryFlagsPassedThroughWebSocket() {
        UpdateUserSettingsReq req = new UpdateUserSettingsReq();
        req.setFsrsEnabled(2);

        BizException exception = assertThrows(BizException.class, () -> userSettingsService.update(1L, req));

        assertEquals(ErrorCode.PARAM_ERROR, exception.getErrorCode());
        verify(settingsMapper, never()).updateById(any(UserSettings.class));
    }

    @Test
    void updateShouldRejectInvalidFsrsMaxIntervalPassedThroughWebSocket() {
        UpdateUserSettingsReq req = new UpdateUserSettingsReq();
        req.setFsrsMaxIntervalDays(0);

        BizException exception = assertThrows(BizException.class, () -> userSettingsService.update(1L, req));

        assertEquals(ErrorCode.PARAM_ERROR, exception.getErrorCode());
        verify(settingsMapper, never()).updateById(any(UserSettings.class));
    }

    @Test
    void getShouldNormalizeLegacyInvalidSettingsBeforeReturning() {
        settings.setCurrentWordbookId(-1L);
        settings.setVoicePreference("jp");
        settings.setAutoPlayAudio(2);
        settings.setLearnMode("grid");
        settings.setListPageSize(999);
        settings.setListDefaultView("learning");
        settings.setListHideWordDefault(2);
        settings.setListHideMeaningDefault(2);
        settings.setAllowSkipReview(3);
        settings.setLearnAheadMinutes(999);
        settings.setTimezoneId("Mars/Base");
        settings.setDayStartHour(20);
        settings.setA4DisplayMode("carousel");
        settings.setA4PopupSeconds(0);
        settings.setFsrsEnabled(2);
        settings.setFsrsDesiredRetention(new BigDecimal("0.50"));
        settings.setFsrsMaxIntervalDays(0);
        settings.setFsrsFuzzEnabled(2);
        settings.setLearningSteps("bad");
        settings.setRelearningSteps("");

        UserSettingsResp resp = userSettingsService.get(1L);

        assertEquals(1L, resp.getCurrentWordbookId());
        assertEquals("US", resp.getVoicePreference());
        assertEquals(0, resp.getAutoPlayAudio());
        assertEquals("CARD", resp.getLearnMode());
        assertEquals(50, resp.getListPageSize());
        assertEquals("LEARNING", resp.getListDefaultView());
        assertEquals(0, resp.getListHideWordDefault());
        assertEquals(0, resp.getListHideMeaningDefault());
        assertEquals(0, resp.getAllowSkipReview());
        assertEquals(20, resp.getLearnAheadMinutes());
        assertEquals("Asia/Shanghai", resp.getTimezoneId());
        assertEquals(4, resp.getDayStartHour());
        assertEquals("STEP", resp.getA4DisplayMode());
        assertEquals(3, resp.getA4PopupSeconds());
        assertEquals(1, resp.getFsrsEnabled());
        assertEquals(0.90d, resp.getFsrsDesiredRetention().doubleValue(), 0.000001d);
        assertEquals(3650, resp.getFsrsMaxIntervalDays());
        assertEquals(1, resp.getFsrsFuzzEnabled());
        assertEquals("10m,30m", resp.getLearningSteps());
        assertEquals("10m", resp.getRelearningSteps());
        verify(settingsMapper).updateById(org.mockito.ArgumentMatchers.<UserSettings>argThat(updated ->
                updated.getCurrentWordbookId().equals(1L)
                        && "LEARNING".equals(updated.getListDefaultView())
                        && "STEP".equals(updated.getA4DisplayMode())
                        && updated.getFsrsEnabled().equals(1)
                        && "10m,30m".equals(updated.getLearningSteps())));
    }
}
