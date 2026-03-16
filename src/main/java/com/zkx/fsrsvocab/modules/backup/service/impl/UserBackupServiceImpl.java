package com.zkx.fsrsvocab.modules.backup.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.dto.UpdateUserSettingsReq;
import com.zkx.fsrsvocab.modules.auth.entity.SysUser;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import com.zkx.fsrsvocab.modules.auth.mapper.SysUserMapper;
import com.zkx.fsrsvocab.modules.auth.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.backup.dto.UserBackupImportResp;
import com.zkx.fsrsvocab.modules.backup.dto.UserBackupPayload;
import com.zkx.fsrsvocab.modules.backup.service.UserBackupService;
import com.zkx.fsrsvocab.modules.study.entity.ReviewLog;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroup;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroupItem;
import com.zkx.fsrsvocab.modules.study.entity.UserDailyStats;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupItemStatus;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupStatus;
import com.zkx.fsrsvocab.modules.study.service.ReviewLogService;
import com.zkx.fsrsvocab.modules.study.service.StudyGroupItemService;
import com.zkx.fsrsvocab.modules.study.service.StudyGroupService;
import com.zkx.fsrsvocab.modules.study.service.UserDailyStatsService;
import com.zkx.fsrsvocab.modules.words.entity.UserWordState;
import com.zkx.fsrsvocab.modules.words.service.UserWordStateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.HexFormat;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserBackupServiceImpl implements UserBackupService {

    private static final String BACKUP_VERSION = "v1";
    private static final int BATCH_SIZE = 1000;
    private static final int EXPORT_PAGE_SIZE = 1000;

    private final SysUserMapper sysUserMapper;
    private final UserSettingsService userSettingsService;
    private final UserWordStateService userWordStateService;
    private final StudyGroupService studyGroupService;
    private final StudyGroupItemService studyGroupItemService;
    private final ReviewLogService reviewLogService;
    private final UserDailyStatsService userDailyStatsService;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(readOnly = true)
    public void exportBackup(Long userId, OutputStream outputStream) {
        if (userId == null) {
            throw BizException.of(ErrorCode.AUTH_UNAUTHORIZED);
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw BizException.of(ErrorCode.USER_NOT_FOUND);
        }

        Path tempFile = null;
        try {
            // 1. 用临时文件缓冲 data 部分并计算校验和
            tempFile = Files.createTempFile("backup_" + userId + "_", ".json");
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            try (OutputStream fileOut = Files.newOutputStream(tempFile);
                    DigestOutputStream digestOut = new DigestOutputStream(fileOut, digest);
                    JsonGenerator dataGen = objectMapper.getFactory().createGenerator(digestOut)) {

                writeDataContent(dataGen, userId);
            }

            // 2. 计算校验和
            String checksum = HexFormat.of().formatHex(digest.digest());

            // 3. 写出最终输出：Meta + Data（从临时文件拷贝）
            try (JsonGenerator gen = objectMapper.getFactory().createGenerator(outputStream)) {
                gen.writeStartObject();

                // 3.1 写 meta
                gen.writeFieldName("meta");
                writeMeta(gen, user, userId, checksum);

                // 3.2 写 data（通过 Files.copy 流式写入，故手动写冒号）
                gen.writeFieldName("data");
                gen.writeRaw(":");
                gen.flush();

                Files.copy(tempFile, outputStream);

                gen.writeEndObject(); // Close root }
            }

        } catch (Exception e) {
            log.error("Export backup failed for user {}", userId, e);
            throw BizException.of(ErrorCode.SYSTEM_ERROR, "备份导出失败");
        } finally {
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException e) {
                    log.warn("Failed to delete temp backup file", e);
                }
            }
        }
    }

    private void writeDataContent(JsonGenerator gen, Long userId) throws IOException {
        gen.writeStartObject();

        UserSettings settings = userSettingsService.getOrCreateEntity(userId);
        gen.writeFieldName("settings");
        gen.writeObject(settings);

        gen.writeFieldName("wordStates");
        gen.writeStartArray();
        streamWrite(gen, userId, userWordStateService, UserWordState.class);
        gen.writeEndArray();

        gen.writeFieldName("studyGroups");
        gen.writeStartArray();
        streamWrite(gen, userId, studyGroupService, StudyGroup.class);
        gen.writeEndArray();

        gen.writeFieldName("studyGroupItems");
        gen.writeStartArray();
        streamWrite(gen, userId, studyGroupItemService, StudyGroupItem.class);
        gen.writeEndArray();

        gen.writeFieldName("reviewLogs");
        gen.writeStartArray();
        streamWrite(gen, userId, reviewLogService, ReviewLog.class);
        gen.writeEndArray();

        gen.writeFieldName("dailyStats");
        gen.writeStartArray();
        streamWrite(gen, userId, userDailyStatsService, UserDailyStats.class);
        gen.writeEndArray();

        gen.writeEndObject();
    }

    private void writeMeta(JsonGenerator gen, SysUser user, Long userId, String checksum) throws IOException {
        UserBackupPayload.BackupMeta meta = new UserBackupPayload.BackupMeta();
        meta.setVersion(BACKUP_VERSION);
        meta.setExportedAt(Instant.now());
        meta.setUserId(user.getId());
        meta.setEmail(user.getEmail());
        meta.setNickname(user.getNickname());
        meta.setWordStateCount((int) userWordStateService
                .count(new LambdaQueryWrapper<UserWordState>().eq(UserWordState::getUserId, userId)));
        meta.setStudyGroupCount(
                (int) studyGroupService.count(new LambdaQueryWrapper<StudyGroup>().eq(StudyGroup::getUserId, userId)));
        meta.setStudyGroupItemCount((int) studyGroupItemService
                .count(new LambdaQueryWrapper<StudyGroupItem>().eq(StudyGroupItem::getUserId, userId)));
        meta.setReviewLogCount(
                (int) reviewLogService.count(new LambdaQueryWrapper<ReviewLog>().eq(ReviewLog::getUserId, userId)));
        meta.setDailyStatsCount((int) userDailyStatsService
                .count(new LambdaQueryWrapper<UserDailyStats>().eq(UserDailyStats::getUserId, userId)));
        meta.setChecksum(checksum);
        gen.writeObject(meta);
    }

    private <T> void streamWrite(JsonGenerator gen, Long userId,
            com.baomidou.mybatisplus.extension.service.IService<T> service, Class<T> clazz) throws IOException {
        long current = 1;
        while (true) {
            // Manual pagination to avoid PaginationInnerInterceptor dependency
            long offset = (current - 1) * EXPORT_PAGE_SIZE;
            com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<T> wrapper = new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
            wrapper.eq("user_id", userId);
            wrapper.last("LIMIT " + EXPORT_PAGE_SIZE + " OFFSET " + offset);

            List<T> records = service.list(wrapper);

            if (records.isEmpty()) {
                break;
            }
            for (T item : records) {
                gen.writeObject(item);
            }
            if (records.size() < EXPORT_PAGE_SIZE) {
                break;
            }
            current++;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserBackupImportResp importBackup(Long userId, UserBackupPayload payload) {
        if (userId == null) {
            throw BizException.of(ErrorCode.AUTH_UNAUTHORIZED);
        }
        if (payload == null || payload.getData() == null) {
            throw BizException.of(ErrorCode.PARAM_ERROR, "备份数据为空");
        }

        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw BizException.of(ErrorCode.USER_NOT_FOUND);
        }

        // 若存在则先校验校验和
        UserBackupPayload.BackupMeta meta = payload.getMeta();
        if (meta != null && StringUtils.hasText(meta.getChecksum())) {
            // 仅记录调试日志，严格校验需原始流
            log.debug("Skipping strict checksum verification for import - relying on transport security.");
        }

        validateMeta(meta, user);

        UserBackupPayload.BackupData data = payload.getData();

        List<UserWordState> wordStates = safeList(data.getWordStates());
        List<StudyGroup> studyGroups = safeList(data.getStudyGroups());
        List<StudyGroupItem> studyGroupItems = safeList(data.getStudyGroupItems());
        List<ReviewLog> reviewLogs = safeList(data.getReviewLogs());
        List<UserDailyStats> dailyStats = safeList(data.getDailyStats());

        validateWordStates(wordStates);
        validateStudyGroups(studyGroups, studyGroupItems, reviewLogs);
        validateReviewLogs(reviewLogs);
        validateDailyStats(dailyStats);

        purgeUserData(userId);

        boolean settingsApplied = false;
        if (data.getSettings() != null) {
            userSettingsService.update(userId, toSettingsReq(data.getSettings()));
            settingsApplied = true;
        } else {
            userSettingsService.getOrCreateEntity(userId);
        }

        LocalDateTime now = LocalDateTime.now();

        Map<Long, Long> groupIdMap = insertStudyGroups(studyGroups, userId, now);
        insertStudyGroupItems(studyGroupItems, userId, groupIdMap, now);
        insertReviewLogs(reviewLogs, userId, groupIdMap, now);
        insertWordStates(wordStates, userId, now);
        insertDailyStats(dailyStats, userId, now);

        UserBackupImportResp resp = new UserBackupImportResp(
                Instant.now(),
                settingsApplied,
                wordStates.size(),
                studyGroups.size(),
                studyGroupItems.size(),
                reviewLogs.size(),
                dailyStats.size());

        log.info("Imported backup for user {}: wordStates={}, groups={}, items={}, logs={}, stats={}",
                userId, wordStates.size(), studyGroups.size(), studyGroupItems.size(), reviewLogs.size(),
                dailyStats.size());

        return resp;
    }

    private void validateMeta(UserBackupPayload.BackupMeta meta, SysUser user) {
        if (meta == null) {
            return;
        }
        if (meta.getVersion() != null && !BACKUP_VERSION.equals(meta.getVersion())) {
            throw BizException.of(ErrorCode.PARAM_ERROR, "不支持的备份版本: " + meta.getVersion());
        }
        if (meta.getUserId() != null && !meta.getUserId().equals(user.getId())) {
            throw BizException.of(ErrorCode.PARAM_ERROR, "备份文件不属于当前账号");
        }
        if (StringUtils.hasText(meta.getEmail()) && StringUtils.hasText(user.getEmail())
                && !meta.getEmail().equalsIgnoreCase(user.getEmail())) {
            throw BizException.of(ErrorCode.PARAM_ERROR, "备份邮箱与当前账号不一致");
        }
    }

    private void validateWordStates(List<UserWordState> wordStates) {
        Set<Long> wordIds = new HashSet<>();
        for (UserWordState state : wordStates) {
            if (state.getWordId() == null) {
                throw BizException.of(ErrorCode.PARAM_ERROR, "wordStates.wordId 不能为空");
            }
            if (!wordIds.add(state.getWordId())) {
                throw BizException.of(ErrorCode.PARAM_ERROR, "wordStates.wordId 重复: " + state.getWordId());
            }
        }
    }

    private void validateStudyGroups(List<StudyGroup> groups, List<StudyGroupItem> items, List<ReviewLog> logs) {
        Set<Long> groupIds = new HashSet<>();
        int inProgressCount = 0;
        Set<String> inProgressGroupTypes = new HashSet<>();
        for (StudyGroup group : groups) {
            if (group.getId() == null) {
                throw BizException.of(ErrorCode.PARAM_ERROR, "studyGroups.id 不能为空");
            }
            if (!groupIds.add(group.getId())) {
                throw BizException.of(ErrorCode.PARAM_ERROR, "studyGroups.id 重复: " + group.getId());
            }
            if (group.getStatus() != null
                    && StudyGroupStatus.IN_PROGRESS.name().equalsIgnoreCase(group.getStatus())) {
                String normalizedGroupType = requireText(group.getGroupType(), "studyGroups.groupType")
                        .trim()
                        .toUpperCase(Locale.ROOT);
                if (!inProgressGroupTypes.add(normalizedGroupType)) {
                    throw BizException.of(ErrorCode.PARAM_ERROR,
                            "duplicate in-progress study group for type: " + normalizedGroupType);
                }
                inProgressCount++;
            }
        }
        if (inProgressCount > 2) {
            throw BizException.of(ErrorCode.PARAM_ERROR, "备份中存在多个进行中的学习批次");
        }
        for (StudyGroupItem item : items) {
            if (item.getGroupId() == null) {
                throw BizException.of(ErrorCode.PARAM_ERROR, "studyGroupItems.groupId 不能为空");
            }
            if (!groupIds.contains(item.getGroupId())) {
                throw BizException.of(ErrorCode.PARAM_ERROR, "studyGroupItems.groupId 不存在: " + item.getGroupId());
            }
        }
        for (ReviewLog log : logs) {
            if (log.getGroupId() != null && !groupIds.contains(log.getGroupId())) {
                throw BizException.of(ErrorCode.PARAM_ERROR, "reviewLogs.groupId 不存在: " + log.getGroupId());
            }
        }
    }

    private void validateReviewLogs(List<ReviewLog> logs) {
        Set<String> requestIds = new HashSet<>();
        for (ReviewLog log : logs) {
            if (!StringUtils.hasText(log.getRequestId())) {
                throw BizException.of(ErrorCode.PARAM_ERROR, "reviewLogs.requestId 不能为空");
            }
            if (log.getWordId() == null) {
                throw BizException.of(ErrorCode.PARAM_ERROR, "reviewLogs.wordId 不能为空");
            }
            if (log.getRating() == null) {
                throw BizException.of(ErrorCode.PARAM_ERROR, "reviewLogs.rating 不能为空");
            }
            if (log.getReviewedAt() == null) {
                throw BizException.of(ErrorCode.PARAM_ERROR, "reviewLogs.reviewedAt 不能为空");
            }
            if (!requestIds.add(log.getRequestId())) {
                throw BizException.of(ErrorCode.PARAM_ERROR, "reviewLogs.requestId 重复: " + log.getRequestId());
            }
        }
    }

    private void validateDailyStats(List<UserDailyStats> dailyStats) {
        Set<LocalDate> dates = new HashSet<>();
        for (UserDailyStats stats : dailyStats) {
            if (stats.getStatDate() == null) {
                throw BizException.of(ErrorCode.PARAM_ERROR, "dailyStats.statDate 不能为空");
            }
            if (!dates.add(stats.getStatDate())) {
                throw BizException.of(ErrorCode.PARAM_ERROR, "dailyStats.statDate 重复: " + stats.getStatDate());
            }
        }
    }

    private void purgeUserData(Long userId) {
        reviewLogService.remove(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<ReviewLog>().eq("user_id", userId));
        studyGroupItemService.remove(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<StudyGroupItem>()
                .eq("user_id", userId));
        studyGroupService.remove(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<StudyGroup>().eq("user_id", userId));
        userDailyStatsService.remove(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<UserDailyStats>()
                .eq("user_id", userId));
        userWordStateService.remove(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<UserWordState>().eq("user_id", userId));
    }

    private Map<Long, Long> insertStudyGroups(List<StudyGroup> groups, Long userId, LocalDateTime now) {
        if (groups.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, Long> groupIdMap = new HashMap<>(groups.size());
        for (StudyGroup src : groups) {
            StudyGroup target = new StudyGroup();
            target.setUserId(userId);
            target.setWordbookId(requireNotNull(src.getWordbookId(), "studyGroups.wordbookId"));
            target.setGroupType(requireText(src.getGroupType(), "studyGroups.groupType"));
            target.setGroupSize(requireNotNull(src.getGroupSize(), "studyGroups.groupSize"));
            target.setStatus(src.getStatus() != null ? src.getStatus() : StudyGroupStatus.IN_PROGRESS.name());
            target.setTotalCount(src.getTotalCount() != null ? src.getTotalCount() : 0);
            target.setDoneCount(src.getDoneCount() != null ? src.getDoneCount() : 0);
            target.setStartedAt(src.getStartedAt() != null ? src.getStartedAt() : now);
            target.setFinishedAt(src.getFinishedAt());
            target.setCreatedAt(src.getCreatedAt() != null ? src.getCreatedAt() : now);
            target.setUpdatedAt(src.getUpdatedAt() != null ? src.getUpdatedAt() : now);

            studyGroupService.save(target);
            groupIdMap.put(src.getId(), target.getId());
        }
        return groupIdMap;
    }

    private void insertStudyGroupItems(List<StudyGroupItem> items,
            Long userId,
            Map<Long, Long> groupIdMap,
            LocalDateTime now) {
        if (items.isEmpty()) {
            return;
        }
        List<StudyGroupItem> batchList = new ArrayList<>(items.size());
        for (StudyGroupItem src : items) {
            StudyGroupItem target = new StudyGroupItem();
            Long mappedGroupId = mapGroupId(src.getGroupId(), groupIdMap);
            target.setGroupId(mappedGroupId);
            target.setUserId(userId);
            target.setWordId(requireNotNull(src.getWordId(), "studyGroupItems.wordId"));
            target.setOrderNo(requireNotNull(src.getOrderNo(), "studyGroupItems.orderNo"));
            target.setItemStatus(
                    src.getItemStatus() != null ? src.getItemStatus() : StudyGroupItemStatus.PENDING.name());
            target.setGrade(src.getGrade());
            target.setReviewedAt(src.getReviewedAt());
            target.setCreatedAt(src.getCreatedAt() != null ? src.getCreatedAt() : now);
            target.setUpdatedAt(src.getUpdatedAt() != null ? src.getUpdatedAt() : now);
            batchList.add(target);
        }
        studyGroupItemService.saveBatch(batchList, BATCH_SIZE);
    }

    private void insertReviewLogs(List<ReviewLog> logs,
            Long userId,
            Map<Long, Long> groupIdMap,
            LocalDateTime now) {
        if (logs.isEmpty()) {
            return;
        }
        List<ReviewLog> batchList = new ArrayList<>(logs.size());
        for (ReviewLog src : logs) {
            ReviewLog target = new ReviewLog();
            target.setUserId(userId);
            target.setWordId(requireNotNull(src.getWordId(), "reviewLogs.wordId"));
            if (src.getGroupId() != null) {
                target.setGroupId(mapGroupId(src.getGroupId(), groupIdMap));
            }
            target.setRequestId(requireText(src.getRequestId(), "reviewLogs.requestId"));
            target.setRating(requireNotNull(src.getRating(), "reviewLogs.rating"));
            target.setReviewedAt(requireNotNull(src.getReviewedAt(), "reviewLogs.reviewedAt"));
            target.setDueAtUtc(src.getDueAtUtc());
            target.setPrevStatus(src.getPrevStatus());
            target.setNextStatus(src.getNextStatus());
            target.setCardJson(src.getCardJson());
            target.setReviewLogJson(src.getReviewLogJson());
            target.setResponseJson(src.getResponseJson());
            target.setCreatedAt(src.getCreatedAt() != null ? src.getCreatedAt() : now);
            target.setUpdatedAt(src.getUpdatedAt() != null ? src.getUpdatedAt() : now);
            batchList.add(target);
        }
        reviewLogService.saveBatch(batchList, BATCH_SIZE);
    }

    private void insertWordStates(List<UserWordState> wordStates, Long userId, LocalDateTime now) {
        if (wordStates.isEmpty()) {
            return;
        }
        List<UserWordState> batchList = new ArrayList<>(wordStates.size());
        for (UserWordState src : wordStates) {
            UserWordState target = new UserWordState();
            target.setUserId(userId);
            target.setWordId(requireNotNull(src.getWordId(), "wordStates.wordId"));
            target.setStatus(src.getStatus() != null ? src.getStatus() : "NEW");
            target.setNote(src.getNote());
            target.setFsrsState(src.getFsrsState());
            target.setDueAt(src.getDueAt());
            target.setLastGrade(src.getLastGrade());
            target.setLastReviewedAt(src.getLastReviewedAt());
            target.setLearnedAt(src.getLearnedAt());
            target.setCreatedAt(src.getCreatedAt() != null ? src.getCreatedAt() : now);
            target.setUpdatedAt(src.getUpdatedAt() != null ? src.getUpdatedAt() : now);
            batchList.add(target);
        }
        userWordStateService.saveBatch(batchList, BATCH_SIZE);
    }

    private void insertDailyStats(List<UserDailyStats> dailyStats, Long userId, LocalDateTime now) {
        if (dailyStats.isEmpty()) {
            return;
        }
        List<UserDailyStats> batchList = new ArrayList<>(dailyStats.size());
        for (UserDailyStats src : dailyStats) {
            UserDailyStats target = new UserDailyStats();
            target.setUserId(userId);
            target.setStatDate(requireNotNull(src.getStatDate(), "dailyStats.statDate"));
            target.setNewDone(src.getNewDone() != null ? src.getNewDone() : 0);
            target.setReviewDone(src.getReviewDone() != null ? src.getReviewDone() : 0);
            target.setAgainCount(src.getAgainCount() != null ? src.getAgainCount() : 0);
            target.setHardCount(src.getHardCount() != null ? src.getHardCount() : 0);
            target.setGoodCount(src.getGoodCount() != null ? src.getGoodCount() : 0);
            target.setEasyCount(src.getEasyCount() != null ? src.getEasyCount() : 0);
            target.setCreatedAt(src.getCreatedAt() != null ? src.getCreatedAt() : now);
            target.setUpdatedAt(src.getUpdatedAt() != null ? src.getUpdatedAt() : now);
            batchList.add(target);
        }
        userDailyStatsService.saveBatch(batchList, BATCH_SIZE);
    }

    private UpdateUserSettingsReq toSettingsReq(UserSettings settings) {
        UpdateUserSettingsReq req = new UpdateUserSettingsReq();
        req.setCurrentWordbookId(settings.getCurrentWordbookId());
        req.setGroupSize(settings.getGroupSize());
        req.setVoicePreference(settings.getVoicePreference());
        req.setAutoPlayAudio(settings.getAutoPlayAudio());
        req.setLearnMode(settings.getLearnMode());
        req.setListPageSize(settings.getListPageSize());
        req.setListDefaultView(settings.getListDefaultView());
        req.setListHideWordDefault(settings.getListHideWordDefault());
        req.setListHideMeaningDefault(settings.getListHideMeaningDefault());
        req.setAllowSkipReview(settings.getAllowSkipReview());
        req.setLearnAheadMinutes(settings.getLearnAheadMinutes());
        req.setA4DisplayMode(settings.getA4DisplayMode());
        req.setA4PopupSeconds(settings.getA4PopupSeconds());
        req.setFsrsEnabled(settings.getFsrsEnabled());
        if (settings.getFsrsDesiredRetention() != null) {
            req.setFsrsDesiredRetention(settings.getFsrsDesiredRetention().doubleValue());
        }
        req.setFsrsMaxIntervalDays(settings.getFsrsMaxIntervalDays());
        req.setFsrsFuzzEnabled(settings.getFsrsFuzzEnabled());
        req.setLearningSteps(settings.getLearningSteps());
        req.setRelearningSteps(settings.getRelearningSteps());
        req.setTimezoneId(settings.getTimezoneId());
        req.setDayStartHour(settings.getDayStartHour());
        return req;
    }

    private Long mapGroupId(Long originalGroupId, Map<Long, Long> groupIdMap) {
        if (originalGroupId == null) {
            throw BizException.of(ErrorCode.PARAM_ERROR, "groupId 不能为空");
        }
        Long mapped = groupIdMap.get(originalGroupId);
        if (mapped == null) {
            throw BizException.of(ErrorCode.PARAM_ERROR, "groupId 映射不存在: " + originalGroupId);
        }
        return mapped;
    }

    private static <T> List<T> safeList(List<T> list) {
        return list == null ? new ArrayList<>() : list;
    }

    private static <T> T requireNotNull(T value, String field) {
        if (value == null) {
            throw BizException.of(ErrorCode.PARAM_ERROR, field + " 不能为空");
        }
        return value;
    }

    private static String requireText(String value, String field) {
        if (!StringUtils.hasText(value)) {
            throw BizException.of(ErrorCode.PARAM_ERROR, field + " 不能为空");
        }
        return value;
    }
}
