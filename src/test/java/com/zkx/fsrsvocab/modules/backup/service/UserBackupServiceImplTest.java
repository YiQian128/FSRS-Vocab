package com.zkx.fsrsvocab.modules.backup.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.zkx.fsrsvocab.modules.auth.entity.SysUser;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import com.zkx.fsrsvocab.modules.auth.mapper.SysUserMapper;
import com.zkx.fsrsvocab.modules.auth.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.backup.dto.UserBackupImportResp;
import com.zkx.fsrsvocab.modules.backup.dto.UserBackupPayload;
import com.zkx.fsrsvocab.modules.backup.service.impl.UserBackupServiceImpl;
import com.zkx.fsrsvocab.modules.study.entity.ReviewLog;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroup;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroupItem;
import com.zkx.fsrsvocab.modules.study.entity.UserDailyStats;
import com.zkx.fsrsvocab.modules.study.service.ReviewLogService;
import com.zkx.fsrsvocab.modules.study.service.StudyGroupItemService;
import com.zkx.fsrsvocab.modules.study.service.StudyGroupService;
import com.zkx.fsrsvocab.modules.study.service.UserDailyStatsService;
import com.zkx.fsrsvocab.modules.words.entity.UserWordState;
import com.zkx.fsrsvocab.modules.words.service.UserWordStateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserBackupServiceImplTest {

        @Mock
        private SysUserMapper sysUserMapper;

        @Mock
        private UserSettingsService userSettingsService;

        @Mock
        private UserWordStateService userWordStateService;

        @Mock
        private StudyGroupService studyGroupService;

        @Mock
        private StudyGroupItemService studyGroupItemService;

        @Mock
        private ReviewLogService reviewLogService;

        @Mock
        private UserDailyStatsService userDailyStatsService;

        @Spy
        private ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

        @InjectMocks
        private UserBackupServiceImpl backupService;

        private SysUser user;
        private UserSettings settings;

        @BeforeEach
        void setUp() {
                user = new SysUser();
                user.setId(1L);
                user.setEmail("test@example.com");
                user.setNickname("tester");

                settings = new UserSettings();
                settings.setUserId(1L);
                settings.setCurrentWordbookId(2L);
                settings.setGroupSize(15);
                settings.setVoicePreference("US");
                settings.setLearnMode("CARD");
                settings.setLearningSteps("10m,30m");
                settings.setRelearningSteps("10m");
        }

        @Test
        @SuppressWarnings("unchecked")
        void exportBackup_shouldStreamData() throws IOException {
                UserWordState wordState = new UserWordState();
                wordState.setUserId(1L);
                wordState.setWordId(101L);
                wordState.setStatus("REVIEW");

                StudyGroup group = new StudyGroup();
                group.setId(11L);
                group.setUserId(1L);
                group.setWordbookId(2L);
                group.setGroupType("NEW");
                group.setGroupSize(15);
                group.setStatus("IN_PROGRESS");

                StudyGroupItem item = new StudyGroupItem();
                item.setId(21L);
                item.setGroupId(11L);
                item.setUserId(1L);
                item.setWordId(101L);
                item.setOrderNo(1);
                item.setItemStatus("DONE");

                ReviewLog log = new ReviewLog();
                log.setId(31L);
                log.setUserId(1L);
                log.setWordId(101L);
                log.setRequestId("req-1");
                log.setRating(3);
                log.setReviewedAt(LocalDateTime.now());

                UserDailyStats stats = new UserDailyStats();
                stats.setId(41L);
                stats.setUserId(1L);
                stats.setStatDate(LocalDate.now());
                stats.setNewDone(1);

                when(sysUserMapper.selectById(1L)).thenReturn(user);
                when(userSettingsService.getOrCreateEntity(1L)).thenReturn(settings);

                // Mock manual pagination (service.list(wrapper))
                // We simulate returning data on first call, empty on second

                when(userWordStateService.list(any(QueryWrapper.class)))
                                .thenReturn(List.of(wordState))
                                .thenReturn(Collections.emptyList());

                when(studyGroupService.list(any(QueryWrapper.class)))
                                .thenReturn(List.of(group))
                                .thenReturn(Collections.emptyList());

                when(studyGroupItemService.list(any(QueryWrapper.class)))
                                .thenReturn(List.of(item))
                                .thenReturn(Collections.emptyList());

                when(reviewLogService.list(any(QueryWrapper.class)))
                                .thenReturn(List.of(log))
                                .thenReturn(Collections.emptyList());

                when(userDailyStatsService.list(any(QueryWrapper.class)))
                                .thenReturn(List.of(stats))
                                .thenReturn(Collections.emptyList());

                // Mock count calls
                when(userWordStateService.count(any())).thenReturn(1L);
                when(studyGroupService.count(any())).thenReturn(1L);
                when(studyGroupItemService.count(any())).thenReturn(1L);
                when(reviewLogService.count(any())).thenReturn(1L);
                when(userDailyStatsService.count(any())).thenReturn(1L);

                ByteArrayOutputStream os = new ByteArrayOutputStream();
                backupService.exportBackup(1L, os);

                UserBackupPayload payload = objectMapper.readValue(os.toByteArray(), UserBackupPayload.class);

                assertNotNull(payload);
                assertNotNull(payload.getMeta());
                assertNotNull(payload.getData());
                assertEquals("v1", payload.getMeta().getVersion());
                assertEquals(1, payload.getMeta().getWordStateCount());
                assertEquals(1, payload.getData().getWordStates().size());
                assertEquals(1, payload.getData().getStudyGroups().size());
        }

    @Test
    @SuppressWarnings("unchecked")
    void importBackup_shouldUseBatchInsert() {
                UserBackupPayload payload = new UserBackupPayload();
                UserBackupPayload.BackupMeta meta = new UserBackupPayload.BackupMeta();
                meta.setVersion("v1");
                meta.setUserId(1L);
                meta.setEmail("test@example.com");
                payload.setMeta(meta);

                StudyGroup srcGroup = new StudyGroup();
                srcGroup.setId(10L);
                srcGroup.setWordbookId(2L);
                srcGroup.setGroupType("NEW");
                srcGroup.setGroupSize(15);
                srcGroup.setStatus("IN_PROGRESS");

                StudyGroupItem srcItem = new StudyGroupItem();
                srcItem.setGroupId(10L);
                srcItem.setWordId(101L);
                srcItem.setOrderNo(1);
                srcItem.setItemStatus("DONE");

                ReviewLog srcLog = new ReviewLog();
                srcLog.setGroupId(10L);
                srcLog.setWordId(101L);
                srcLog.setRequestId("req-1");
                srcLog.setRating(3);
                srcLog.setReviewedAt(LocalDateTime.now());

                UserWordState srcState = new UserWordState();
                srcState.setWordId(101L);
                srcState.setStatus("REVIEW");

                UserDailyStats srcStats = new UserDailyStats();
                srcStats.setStatDate(LocalDate.now());
                srcStats.setNewDone(2);
                srcStats.setReviewDone(1);

                UserBackupPayload.BackupData data = new UserBackupPayload.BackupData();
                data.setSettings(settings);
                data.setStudyGroups(List.of(srcGroup));
                data.setStudyGroupItems(List.of(srcItem));
                data.setReviewLogs(List.of(srcLog));
                data.setWordStates(List.of(srcState));
                data.setDailyStats(List.of(srcStats));
                payload.setData(data);

                when(sysUserMapper.selectById(1L)).thenReturn(user);

                AtomicLong groupIdSeq = new AtomicLong(100L);
                // StudyGroup uses save(entity)
                doAnswer(invocation -> {
                        StudyGroup inserted = invocation.getArgument(0);
                        inserted.setId(groupIdSeq.getAndIncrement());
                        return true;
                }).when(studyGroupService).save(any(StudyGroup.class));

                UserBackupImportResp resp = backupService.importBackup(1L, payload);

                assertNotNull(resp);

                // Verify save(single) for groups
                verify(studyGroupService).save(any(StudyGroup.class));

                // Verify saveBatch for others
                verify(studyGroupItemService).saveBatch(any(List.class), eq(1000));
                verify(reviewLogService).saveBatch(any(List.class), eq(1000));
                verify(userWordStateService).saveBatch(any(List.class), eq(1000));
                verify(userDailyStatsService).saveBatch(any(List.class), eq(1000));

                // Check ID mapping
                ArgumentCaptor<List<StudyGroupItem>> itemCaptor = ArgumentCaptor.forClass(List.class);
                verify(studyGroupItemService).saveBatch(itemCaptor.capture(), anyInt());
                assertEquals(100L, itemCaptor.getValue().get(0).getGroupId());

                verify(reviewLogService).remove(any(QueryWrapper.class));
        }

        @Test
        void importBackup_shouldAcceptMissingMeta() {
                UserBackupPayload payload = new UserBackupPayload();
                UserBackupPayload.BackupData data = new UserBackupPayload.BackupData();
                data.setSettings(settings);
                payload.setData(data);

                when(sysUserMapper.selectById(1L)).thenReturn(user);
                when(userSettingsService.update(eq(1L), any())).thenReturn(null);

                UserBackupImportResp resp = backupService.importBackup(1L, payload);

                assertNotNull(resp);
                assertEquals(0, resp.getWordStateCount());
                assertEquals(0, resp.getStudyGroupCount());
                assertEquals(0, resp.getStudyGroupItemCount());
                assertEquals(0, resp.getReviewLogCount());
                assertEquals(0, resp.getDailyStatsCount());
                verify(userSettingsService).update(eq(1L), any());
        }

        @Test
        void importBackup_shouldAllowOneInProgressGroupPerType() {
                UserBackupPayload payload = new UserBackupPayload();
                UserBackupPayload.BackupMeta meta = new UserBackupPayload.BackupMeta();
                meta.setVersion("v1");
                meta.setUserId(1L);
                meta.setEmail("test@example.com");
                payload.setMeta(meta);

                StudyGroup newGroup = new StudyGroup();
                newGroup.setId(10L);
                newGroup.setWordbookId(2L);
                newGroup.setGroupType("NEW");
                newGroup.setGroupSize(15);
                newGroup.setStatus("IN_PROGRESS");

                StudyGroup reviewGroup = new StudyGroup();
                reviewGroup.setId(11L);
                reviewGroup.setWordbookId(2L);
                reviewGroup.setGroupType("REVIEW");
                reviewGroup.setGroupSize(15);
                reviewGroup.setStatus("IN_PROGRESS");

                UserBackupPayload.BackupData data = new UserBackupPayload.BackupData();
                data.setSettings(settings);
                data.setStudyGroups(List.of(newGroup, reviewGroup));
                payload.setData(data);

                when(sysUserMapper.selectById(1L)).thenReturn(user);

                AtomicLong groupIdSeq = new AtomicLong(100L);
                doAnswer(invocation -> {
                        StudyGroup inserted = invocation.getArgument(0);
                        inserted.setId(groupIdSeq.getAndIncrement());
                        return true;
                }).when(studyGroupService).save(any(StudyGroup.class));

                UserBackupImportResp resp = backupService.importBackup(1L, payload);

                assertNotNull(resp);
                assertEquals(2, resp.getStudyGroupCount());
        }
}
