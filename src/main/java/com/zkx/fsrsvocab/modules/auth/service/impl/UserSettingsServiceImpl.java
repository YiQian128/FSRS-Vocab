package com.zkx.fsrsvocab.modules.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.constants.Defaults;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.dto.UpdateUserSettingsReq;
import com.zkx.fsrsvocab.modules.auth.dto.UserSettingsResp;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import com.zkx.fsrsvocab.modules.auth.mapper.UserSettingsMapper;
import com.zkx.fsrsvocab.modules.auth.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.wordbook.mapper.WordbookMapper;
import com.zkx.fsrsvocab.modules.study.fsrs.FsrsStepParser;
import com.zkx.fsrsvocab.modules.study.service.StudyGroupGuard;
import com.zkx.fsrsvocab.modules.study.util.StudyTime;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Objects;

/**
 * UserSettingsServiceImpl：用户设置的读写与默认值兜底（M2/M4 共用）。
 * <p>
 * 设计目标：
 * <ul>
 *   <li>任何已注册用户必须存在 user_settings；读取时使用 getOrCreateEntity() 幂等兜底。</li>
 *   <li>默认值来源单点化：buildDefaultSettingsEntity() 生成完整默认实体，避免默认值散落导致漂移。</li>
 *   <li>并发安全：首次初始化可能被并发触发，插入时捕获 DuplicateKey 后回读。</li>
 *   <li>一致性约束：存在进行中学习批次时，锁定 current_wordbook_id 与 group_size 的修改。</li>
 *   <li>输入校验：current_wordbook_id 写入前校验词书存在，避免 FK 运行期异常。</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class UserSettingsServiceImpl implements UserSettingsService {

    private final UserSettingsMapper settingsMapper;
    private final WordbookMapper wordbookMapper;
    private final StudyGroupGuard studyGroupGuard;

    private static final long DEFAULT_WORDBOOK_ID = 1L;
    private static final int DEFAULT_GROUP_SIZE = 20;
    private static final String DEFAULT_VOICE_PREFERENCE = "US";
    private static final int DEFAULT_AUTO_PLAY_AUDIO = 0;
    private static final String DEFAULT_LEARN_MODE = "CARD";
    private static final int DEFAULT_LIST_PAGE_SIZE = 50;
    private static final String DEFAULT_LIST_VIEW = "ALL";
    private static final int DEFAULT_LIST_HIDE_WORD = 0;
    private static final int DEFAULT_LIST_HIDE_MEANING = 0;
    private static final int DEFAULT_ALLOW_SKIP_REVIEW = 0;
    private static final int DEFAULT_LEARN_AHEAD_MINUTES = 20;
    private static final String DEFAULT_TIMEZONE_ID = "Asia/Shanghai";
    private static final int DEFAULT_DAY_START_HOUR = 4;
    private static final String DEFAULT_A4_DISPLAY_MODE = "STEP";
    private static final int DEFAULT_A4_POPUP_SECONDS = 3;
    private static final int DEFAULT_FSRS_ENABLED = 1;
    private static final BigDecimal DEFAULT_FSRS_DESIRED_RETENTION = new BigDecimal("0.90");
    private static final int DEFAULT_FSRS_MAX_INTERVAL_DAYS = 3650;
    private static final int DEFAULT_FSRS_FUZZ_ENABLED = 1;
    private static final String DEFAULT_LEARNING_STEPS = "10m,30m";
    private static final String DEFAULT_RELEARNING_STEPS = "10m";
    private static final int MAX_FSRS_STEPS = 5;
    private static final Duration ONE_DAY = Duration.ofDays(1);

    private UserSettings buildDefaultSettingsEntity(Long userId) {
        UserSettings s = new UserSettings();
        s.setUserId(userId);
        s.setCurrentWordbookId(DEFAULT_WORDBOOK_ID);
        s.setGroupSize(DEFAULT_GROUP_SIZE);
        s.setVoicePreference(DEFAULT_VOICE_PREFERENCE);
        s.setAutoPlayAudio(DEFAULT_AUTO_PLAY_AUDIO);
        s.setLearnMode(DEFAULT_LEARN_MODE);
        s.setListPageSize(DEFAULT_LIST_PAGE_SIZE);
        s.setListDefaultView(DEFAULT_LIST_VIEW);
        s.setListHideWordDefault(DEFAULT_LIST_HIDE_WORD);
        s.setListHideMeaningDefault(DEFAULT_LIST_HIDE_MEANING);
        s.setAllowSkipReview(DEFAULT_ALLOW_SKIP_REVIEW);
        s.setLearnAheadMinutes(DEFAULT_LEARN_AHEAD_MINUTES);
        s.setTimezoneId(DEFAULT_TIMEZONE_ID);
        s.setDayStartHour(DEFAULT_DAY_START_HOUR);
        s.setA4DisplayMode(DEFAULT_A4_DISPLAY_MODE);
        s.setA4PopupSeconds(DEFAULT_A4_POPUP_SECONDS);
        s.setFsrsEnabled(DEFAULT_FSRS_ENABLED);
        s.setFsrsDesiredRetention(DEFAULT_FSRS_DESIRED_RETENTION);
        s.setFsrsMaxIntervalDays(DEFAULT_FSRS_MAX_INTERVAL_DAYS);
        s.setFsrsFuzzEnabled(DEFAULT_FSRS_FUZZ_ENABLED);
        s.setLearningSteps(DEFAULT_LEARNING_STEPS);
        s.setRelearningSteps(DEFAULT_RELEARNING_STEPS);
        return s;
    }

    @Override
    @Transactional
    public UserSettings getOrCreateEntity(Long userId) {
        UserSettings s = settingsMapper.selectOne(new LambdaQueryWrapper<UserSettings>()
                .eq(UserSettings::getUserId, userId)
                .last("LIMIT 1"));
        if (s != null) {
            return normalizePersistedSettings(s);
        }

        try {
            settingsMapper.insert(buildDefaultSettingsEntity(userId));
        } catch (DuplicateKeyException ignore) {
            // 并发创建，忽略
        }

        s = settingsMapper.selectOne(new LambdaQueryWrapper<UserSettings>()
                .eq(UserSettings::getUserId, userId)
                .last("LIMIT 1"));

        if (s == null) {
            throw BizException.of(ErrorCode.SYSTEM_ERROR);
        }
        return normalizePersistedSettings(s);
    }

    @Override
    public UserSettingsResp get(Long userId) {
        return toRespWithDefault(getOrCreateEntity(userId));
    }

    @Override
    @Transactional
    public UserSettingsResp update(Long userId, UpdateUserSettingsReq req) {
        UserSettings s = getOrCreateEntity(userId);
        final boolean hasInProgressGroup = studyGroupGuard.hasInProgressGroup(userId);
        final boolean shouldAbortStudyGroups = hasInProgressGroup && shouldAbortInProgressGroups(s, req);

        if (req.getCurrentWordbookId() != null) {
            Long v = req.getCurrentWordbookId();
            if (v <= 0) {
                throw BizException.of(ErrorCode.PARAM_ERROR);
            }
            if (wordbookMapper.selectById(v) == null) {
                throw BizException.of(ErrorCode.WORDBOOK_NOT_FOUND);
            }
            s.setCurrentWordbookId(v);
        }

        if (req.getGroupSize() != null) {
            int v = req.getGroupSize();
            if (v < 1 || v > Defaults.MAX_GROUP_SIZE) {
                throw BizException.of(ErrorCode.PARAM_ERROR);
            }
            s.setGroupSize(v);
        }

        if (req.getVoicePreference() != null) {
            String v = req.getVoicePreference().trim().toUpperCase();
            if (!("US".equals(v) || "UK".equals(v))) {
                throw BizException.of(ErrorCode.PARAM_ERROR);
            }
            s.setVoicePreference(v);
        }

        if (req.getAutoPlayAudio() != null) {
            int v = req.getAutoPlayAudio();
            if (!(v == 0 || v == 1)) {
                throw BizException.of(ErrorCode.PARAM_ERROR);
            }
            s.setAutoPlayAudio(v);
        }

        if (req.getLearnMode() != null) {
            String v = req.getLearnMode().trim().toUpperCase();
            if (!("CARD".equals(v) || "A4".equals(v) || "LIST".equals(v))) {
                throw BizException.of(ErrorCode.PARAM_ERROR);
            }
            s.setLearnMode(v);
        }

        if (req.getListPageSize() != null) {
            int v = req.getListPageSize();
            if (v < Defaults.MIN_LIST_PAGE_SIZE || v > Defaults.MAX_LIST_PAGE_SIZE) {
                throw BizException.of(ErrorCode.PARAM_ERROR);
            }
            s.setListPageSize(v);
        }

        if (req.getListDefaultView() != null) {
            s.setListDefaultView(validateListDefaultView(req.getListDefaultView()));
        }
        if (req.getListHideWordDefault() != null) {
            s.setListHideWordDefault(validateBinaryFlag(req.getListHideWordDefault()));
        }
        if (req.getListHideMeaningDefault() != null) {
            s.setListHideMeaningDefault(validateBinaryFlag(req.getListHideMeaningDefault()));
        }
        if (req.getAllowSkipReview() != null) {
            s.setAllowSkipReview(validateBinaryFlag(req.getAllowSkipReview()));
        }

        if (req.getLearnAheadMinutes() != null) {
            int v = req.getLearnAheadMinutes();
            if (v < 0 || v > Defaults.MAX_LEARN_AHEAD_MINUTES) {
                throw BizException.of(ErrorCode.INVALID_LEARN_AHEAD, "learnAheadMinutes must be between 0 and " + Defaults.MAX_LEARN_AHEAD_MINUTES);
            }
            s.setLearnAheadMinutes(v);
        }

        if (req.getA4DisplayMode() != null) {
            s.setA4DisplayMode(validateA4DisplayMode(req.getA4DisplayMode()));
        }
        if (req.getA4PopupSeconds() != null) {
            s.setA4PopupSeconds(validateA4PopupSeconds(req.getA4PopupSeconds()));
        }

        if (req.getFsrsEnabled() != null) {
            s.setFsrsEnabled(validateBinaryFlag(req.getFsrsEnabled()));
        }

        if (req.getFsrsDesiredRetention() != null) {
            double v = req.getFsrsDesiredRetention();
            if (v < 0.80 || v > 0.95) {
                throw BizException.of(ErrorCode.PARAM_ERROR);
            }
            s.setFsrsDesiredRetention(BigDecimal.valueOf(v));
        }

        if (req.getFsrsMaxIntervalDays() != null) {
            s.setFsrsMaxIntervalDays(validateFsrsMaxIntervalDays(req.getFsrsMaxIntervalDays()));
        }
        if (req.getFsrsFuzzEnabled() != null) {
            s.setFsrsFuzzEnabled(validateBinaryFlag(req.getFsrsFuzzEnabled()));
        }

        Integer effectiveFsrsEnabled = req.getFsrsEnabled() != null ? req.getFsrsEnabled() : s.getFsrsEnabled();
        String effectiveLearningSteps = req.getLearningSteps() != null ? req.getLearningSteps().trim() : s.getLearningSteps();
        String effectiveRelearningSteps = req.getRelearningSteps() != null ? req.getRelearningSteps().trim() : s.getRelearningSteps();
        validateFsrsStepsIfEnabled(effectiveFsrsEnabled, effectiveLearningSteps, effectiveRelearningSteps);

        if (req.getLearningSteps() != null) {
            s.setLearningSteps(req.getLearningSteps().trim());
        }

        if (req.getRelearningSteps() != null) {
            s.setRelearningSteps(req.getRelearningSteps().trim());
        }

        if (req.getTimezoneId() != null) {
            String tz = req.getTimezoneId().trim();
            if (tz.isEmpty()) {
                s.setTimezoneId(DEFAULT_TIMEZONE_ID);
            } else {
                try {
                    java.time.ZoneId.of(tz);
                } catch (Exception e) {
                    throw BizException.of(ErrorCode.PARAM_ERROR, "invalid timezone_id: " + tz);
                }
                s.setTimezoneId(tz);
            }
        }

        if (req.getDayStartHour() != null) {
            Integer h = req.getDayStartHour();
            if (h < 0 || h > 12) {
                throw BizException.of(ErrorCode.PARAM_ERROR, "day_start_hour must be between 0 and 12");
            }
            s.setDayStartHour(h);
        }

        settingsMapper.updateById(s);
        if (shouldAbortStudyGroups) {
            studyGroupGuard.abortInProgressGroups(userId, StudyTime.nowUtc());
        }

        UserSettings latest = settingsMapper.selectById(s.getId());
        return toRespWithDefault(latest);
    }

    private boolean shouldAbortInProgressGroups(UserSettings current, UpdateUserSettingsReq req) {
        if (current == null || req == null) {
            return false;
        }
        return hasCurrentWordbookChanged(current, req)
                || hasGroupSizeChanged(current, req)
                || hasLearnAheadChanged(current, req)
                || hasFsrsPolicyChanged(current, req);
    }

    private boolean hasCurrentWordbookChanged(UserSettings current, UpdateUserSettingsReq req) {
        return req.getCurrentWordbookId() != null
                && !Objects.equals(resolveCurrentWordbookId(current), req.getCurrentWordbookId());
    }

    private boolean hasGroupSizeChanged(UserSettings current, UpdateUserSettingsReq req) {
        return req.getGroupSize() != null
                && resolveGroupSize(current) != req.getGroupSize();
    }

    private boolean hasLearnAheadChanged(UserSettings current, UpdateUserSettingsReq req) {
        return req.getLearnAheadMinutes() != null
                && resolveLearnAheadMinutes(current) != req.getLearnAheadMinutes();
    }

    private boolean hasFsrsPolicyChanged(UserSettings current, UpdateUserSettingsReq req) {
        if (req.getFsrsEnabled() != null && resolveFsrsEnabled(current) != req.getFsrsEnabled()) {
            return true;
        }
        if (req.getFsrsDesiredRetention() != null
                && resolveFsrsDesiredRetention(current).compareTo(BigDecimal.valueOf(req.getFsrsDesiredRetention())) != 0) {
            return true;
        }
        if (req.getFsrsMaxIntervalDays() != null
                && resolveFsrsMaxIntervalDays(current) != req.getFsrsMaxIntervalDays()) {
            return true;
        }
        if (req.getFsrsFuzzEnabled() != null
                && resolveFsrsFuzzEnabled(current) != req.getFsrsFuzzEnabled()) {
            return true;
        }
        if (req.getLearningSteps() != null
                && !Objects.equals(resolveLearningSteps(current), req.getLearningSteps().trim())) {
            return true;
        }
        return req.getRelearningSteps() != null
                && !Objects.equals(resolveRelearningSteps(current), req.getRelearningSteps().trim());
    }

    private Long resolveCurrentWordbookId(UserSettings settings) {
        return settings.getCurrentWordbookId() != null ? settings.getCurrentWordbookId() : Defaults.DEFAULT_WORDBOOK_ID;
    }

    private int resolveGroupSize(UserSettings settings) {
        return settings.getGroupSize() != null ? settings.getGroupSize() : Defaults.DEFAULT_GROUP_SIZE;
    }

    private int resolveLearnAheadMinutes(UserSettings settings) {
        return settings.getLearnAheadMinutes() != null ? settings.getLearnAheadMinutes() : Defaults.DEFAULT_LEARN_AHEAD_MINUTES;
    }

    private int resolveFsrsEnabled(UserSettings settings) {
        return settings.getFsrsEnabled() != null ? settings.getFsrsEnabled() : DEFAULT_FSRS_ENABLED;
    }

    private BigDecimal resolveFsrsDesiredRetention(UserSettings settings) {
        return settings.getFsrsDesiredRetention() != null ? settings.getFsrsDesiredRetention() : DEFAULT_FSRS_DESIRED_RETENTION;
    }

    private int resolveFsrsMaxIntervalDays(UserSettings settings) {
        return settings.getFsrsMaxIntervalDays() != null ? settings.getFsrsMaxIntervalDays() : DEFAULT_FSRS_MAX_INTERVAL_DAYS;
    }

    private int resolveFsrsFuzzEnabled(UserSettings settings) {
        return settings.getFsrsFuzzEnabled() != null ? settings.getFsrsFuzzEnabled() : DEFAULT_FSRS_FUZZ_ENABLED;
    }

    private String resolveLearningSteps(UserSettings settings) {
        return settings.getLearningSteps() != null ? settings.getLearningSteps() : DEFAULT_LEARNING_STEPS;
    }

    private String resolveRelearningSteps(UserSettings settings) {
        return settings.getRelearningSteps() != null ? settings.getRelearningSteps() : DEFAULT_RELEARNING_STEPS;
    }

    private static void validateFsrsStepsIfEnabled(Integer fsrsEnabled, String learningSteps, String relearningSteps) {
        if (fsrsEnabled == null || fsrsEnabled != 1) {
            return;
        }
        validateOneSteps(learningSteps, ErrorCode.INVALID_LEARNING_STEPS);
        validateOneSteps(relearningSteps, ErrorCode.INVALID_RELEARNING_STEPS);
    }

    private static void validateOneSteps(String stepsStr, ErrorCode errorCode) {
        if (stepsStr == null || stepsStr.trim().isEmpty()) {
            return;
        }
        final Duration[] steps;
        try {
            steps = FsrsStepParser.parseStepsStrict(stepsStr);
        } catch (IllegalArgumentException e) {
            throw BizException.of(errorCode, e.getMessage());
        }
        if (steps.length > MAX_FSRS_STEPS) {
            throw BizException.of(errorCode, "steps 数量过多（最多 " + MAX_FSRS_STEPS + " 步）");
        }
        for (Duration d : steps) {
            if (!d.minus(ONE_DAY).isNegative()) {
                throw BizException.of(errorCode, "FSRS 模式下每一步必须 < 1 天");
            }
        }
    }

    private int validateBinaryFlag(Integer value) {
        if (value == null || (value != 0 && value != 1)) {
            throw BizException.of(ErrorCode.PARAM_ERROR);
        }
        return value;
    }

    private String validateListDefaultView(String value) {
        String normalized = normalizeUpperToken(value);
        if (!"ALL".equals(normalized)
                && !"NEW".equals(normalized)
                && !"LEARNING".equals(normalized)
                && !"REVIEW".equals(normalized)) {
            throw BizException.of(ErrorCode.PARAM_ERROR);
        }
        return normalized;
    }

    private String validateA4DisplayMode(String value) {
        String normalized = normalizeUpperToken(value);
        if (!"STEP".equals(normalized) && !"FULL".equals(normalized)) {
            throw BizException.of(ErrorCode.PARAM_ERROR);
        }
        return normalized;
    }

    private int validateA4PopupSeconds(Integer value) {
        if (value == null || value < 1 || value > 60) {
            throw BizException.of(ErrorCode.PARAM_ERROR);
        }
        return value;
    }

    private int validateFsrsMaxIntervalDays(Integer value) {
        if (value == null || value < 1 || value > 36500) {
            throw BizException.of(ErrorCode.PARAM_ERROR);
        }
        return value;
    }

    private String normalizeUpperToken(String value) {
        if (value == null) {
            throw BizException.of(ErrorCode.PARAM_ERROR);
        }
        String normalized = value.trim().toUpperCase();
        if (normalized.isEmpty()) {
            throw BizException.of(ErrorCode.PARAM_ERROR);
        }
        return normalized;
    }

    private UserSettingsResp toRespWithDefault(UserSettings s) {
        Long currentWordbookId = s.getCurrentWordbookId() != null ? s.getCurrentWordbookId() : Defaults.DEFAULT_WORDBOOK_ID;
        Integer groupSize = s.getGroupSize() != null ? s.getGroupSize() : Defaults.DEFAULT_GROUP_SIZE;
        String voicePreference = s.getVoicePreference() != null ? s.getVoicePreference() : "US";
        Integer autoPlayAudio = s.getAutoPlayAudio() != null ? s.getAutoPlayAudio() : DEFAULT_AUTO_PLAY_AUDIO;
        String learnMode = s.getLearnMode() != null ? s.getLearnMode() : "CARD";
        Integer listPageSize = s.getListPageSize() != null ? s.getListPageSize() : Defaults.DEFAULT_LIST_PAGE_SIZE;
        String listDefaultView = s.getListDefaultView() != null ? s.getListDefaultView() : "ALL";
        Integer listHideWordDefault = s.getListHideWordDefault() != null ? s.getListHideWordDefault() : 0;
        Integer listHideMeaningDefault = s.getListHideMeaningDefault() != null ? s.getListHideMeaningDefault() : 0;
        Integer allowSkipReview = s.getAllowSkipReview() != null ? s.getAllowSkipReview() : 0;
        Integer learnAheadMinutes = s.getLearnAheadMinutes() != null ? s.getLearnAheadMinutes() : Defaults.DEFAULT_LEARN_AHEAD_MINUTES;
        String timezoneId = s.getTimezoneId() != null ? s.getTimezoneId() : DEFAULT_TIMEZONE_ID;
        Integer dayStartHour = s.getDayStartHour() != null ? s.getDayStartHour() : DEFAULT_DAY_START_HOUR;
        String a4DisplayMode = s.getA4DisplayMode() != null ? s.getA4DisplayMode() : "STEP";
        Integer a4PopupSeconds = s.getA4PopupSeconds() != null ? s.getA4PopupSeconds() : 3;
        Integer fsrsEnabled = s.getFsrsEnabled() != null ? s.getFsrsEnabled() : 1;
        BigDecimal fsrsDesiredRetention = s.getFsrsDesiredRetention() != null ? s.getFsrsDesiredRetention() : new BigDecimal("0.90");
        Integer fsrsMaxIntervalDays = s.getFsrsMaxIntervalDays() != null ? s.getFsrsMaxIntervalDays() : 3650;
        Integer fsrsFuzzEnabled = s.getFsrsFuzzEnabled() != null ? s.getFsrsFuzzEnabled() : 1;
        String learningSteps = s.getLearningSteps() != null ? s.getLearningSteps() : "10m,30m";
        String relearningSteps = s.getRelearningSteps() != null ? s.getRelearningSteps() : "10m";

        return new UserSettingsResp(
                currentWordbookId,
                groupSize, voicePreference, autoPlayAudio, learnMode, listPageSize,
                listDefaultView, listHideWordDefault, listHideMeaningDefault, allowSkipReview, learnAheadMinutes, timezoneId, dayStartHour,
                a4DisplayMode, a4PopupSeconds,
                fsrsEnabled, fsrsDesiredRetention, fsrsMaxIntervalDays, fsrsFuzzEnabled,
                learningSteps, relearningSteps
        );
    }

    private UserSettings normalizePersistedSettings(UserSettings settings) {
        boolean changed = false;

        if (settings.getCurrentWordbookId() == null
                || settings.getCurrentWordbookId() <= 0
                || wordbookMapper.selectById(settings.getCurrentWordbookId()) == null) {
            settings.setCurrentWordbookId(DEFAULT_WORDBOOK_ID);
            changed = true;
        }

        Integer groupSize = settings.getGroupSize();
        if (groupSize == null || groupSize < 1 || groupSize > Defaults.MAX_GROUP_SIZE) {
            settings.setGroupSize(DEFAULT_GROUP_SIZE);
            changed = true;
        }

        String voicePreference = normalizeUpperTokenOrDefault(settings.getVoicePreference(), DEFAULT_VOICE_PREFERENCE);
        if (!"US".equals(voicePreference) && !"UK".equals(voicePreference)) {
            voicePreference = DEFAULT_VOICE_PREFERENCE;
        }
        if (!Objects.equals(settings.getVoicePreference(), voicePreference)) {
            settings.setVoicePreference(voicePreference);
            changed = true;
        }

        changed |= normalizeBinaryFlag(settings.getAutoPlayAudio(), DEFAULT_AUTO_PLAY_AUDIO, settings::setAutoPlayAudio);

        String learnMode = normalizeUpperTokenOrDefault(settings.getLearnMode(), DEFAULT_LEARN_MODE);
        if (!"CARD".equals(learnMode) && !"A4".equals(learnMode) && !"LIST".equals(learnMode)) {
            learnMode = DEFAULT_LEARN_MODE;
        }
        if (!Objects.equals(settings.getLearnMode(), learnMode)) {
            settings.setLearnMode(learnMode);
            changed = true;
        }

        Integer listPageSize = settings.getListPageSize();
        if (listPageSize == null
                || listPageSize < Defaults.MIN_LIST_PAGE_SIZE
                || listPageSize > Defaults.MAX_LIST_PAGE_SIZE) {
            settings.setListPageSize(DEFAULT_LIST_PAGE_SIZE);
            changed = true;
        }

        String listDefaultView = normalizeUpperTokenOrDefault(settings.getListDefaultView(), DEFAULT_LIST_VIEW);
        if (!"ALL".equals(listDefaultView)
                && !"NEW".equals(listDefaultView)
                && !"LEARNING".equals(listDefaultView)
                && !"REVIEW".equals(listDefaultView)) {
            listDefaultView = DEFAULT_LIST_VIEW;
        }
        if (!Objects.equals(settings.getListDefaultView(), listDefaultView)) {
            settings.setListDefaultView(listDefaultView);
            changed = true;
        }

        changed |= normalizeBinaryFlag(settings.getListHideWordDefault(), DEFAULT_LIST_HIDE_WORD, settings::setListHideWordDefault);
        changed |= normalizeBinaryFlag(settings.getListHideMeaningDefault(), DEFAULT_LIST_HIDE_MEANING,
                settings::setListHideMeaningDefault);
        changed |= normalizeBinaryFlag(settings.getAllowSkipReview(), DEFAULT_ALLOW_SKIP_REVIEW, settings::setAllowSkipReview);

        Integer learnAheadMinutes = settings.getLearnAheadMinutes();
        if (learnAheadMinutes == null || learnAheadMinutes < 0 || learnAheadMinutes > Defaults.MAX_LEARN_AHEAD_MINUTES) {
            settings.setLearnAheadMinutes(DEFAULT_LEARN_AHEAD_MINUTES);
            changed = true;
        }

        String timezoneId = settings.getTimezoneId();
        if (timezoneId == null || timezoneId.trim().isEmpty() || !isValidTimezone(timezoneId.trim())) {
            settings.setTimezoneId(DEFAULT_TIMEZONE_ID);
            changed = true;
        } else if (!Objects.equals(settings.getTimezoneId(), timezoneId.trim())) {
            settings.setTimezoneId(timezoneId.trim());
            changed = true;
        }

        Integer dayStartHour = settings.getDayStartHour();
        if (dayStartHour == null || dayStartHour < 0 || dayStartHour > 12) {
            settings.setDayStartHour(DEFAULT_DAY_START_HOUR);
            changed = true;
        }

        String a4DisplayMode = normalizeUpperTokenOrDefault(settings.getA4DisplayMode(), DEFAULT_A4_DISPLAY_MODE);
        if (!"STEP".equals(a4DisplayMode) && !"FULL".equals(a4DisplayMode)) {
            a4DisplayMode = DEFAULT_A4_DISPLAY_MODE;
        }
        if (!Objects.equals(settings.getA4DisplayMode(), a4DisplayMode)) {
            settings.setA4DisplayMode(a4DisplayMode);
            changed = true;
        }

        Integer a4PopupSeconds = settings.getA4PopupSeconds();
        if (a4PopupSeconds == null || a4PopupSeconds < 1 || a4PopupSeconds > 60) {
            settings.setA4PopupSeconds(DEFAULT_A4_POPUP_SECONDS);
            changed = true;
        }

        changed |= normalizeBinaryFlag(settings.getFsrsEnabled(), DEFAULT_FSRS_ENABLED, settings::setFsrsEnabled);

        BigDecimal desiredRetention = settings.getFsrsDesiredRetention();
        if (desiredRetention == null
                || desiredRetention.compareTo(new BigDecimal("0.80")) < 0
                || desiredRetention.compareTo(new BigDecimal("0.95")) > 0) {
            settings.setFsrsDesiredRetention(DEFAULT_FSRS_DESIRED_RETENTION);
            changed = true;
        }

        Integer fsrsMaxIntervalDays = settings.getFsrsMaxIntervalDays();
        if (fsrsMaxIntervalDays == null || fsrsMaxIntervalDays < 1 || fsrsMaxIntervalDays > 36500) {
            settings.setFsrsMaxIntervalDays(DEFAULT_FSRS_MAX_INTERVAL_DAYS);
            changed = true;
        }

        changed |= normalizeBinaryFlag(settings.getFsrsFuzzEnabled(), DEFAULT_FSRS_FUZZ_ENABLED, settings::setFsrsFuzzEnabled);

        String learningSteps = normalizeFsrsSteps(settings.getLearningSteps(), DEFAULT_LEARNING_STEPS);
        if (!Objects.equals(settings.getLearningSteps(), learningSteps)) {
            settings.setLearningSteps(learningSteps);
            changed = true;
        }

        String relearningSteps = normalizeFsrsSteps(settings.getRelearningSteps(), DEFAULT_RELEARNING_STEPS);
        if (!Objects.equals(settings.getRelearningSteps(), relearningSteps)) {
            settings.setRelearningSteps(relearningSteps);
            changed = true;
        }

        if (changed) {
            settingsMapper.updateById(settings);
        }
        return settings;
    }

    private boolean normalizeBinaryFlag(Integer currentValue, int defaultValue, java.util.function.Consumer<Integer> setter) {
        if (currentValue != null && (currentValue == 0 || currentValue == 1)) {
            return false;
        }
        setter.accept(defaultValue);
        return true;
    }

    private String normalizeUpperTokenOrDefault(String value, String defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        String normalized = value.trim().toUpperCase();
        return normalized.isEmpty() ? defaultValue : normalized;
    }

    private boolean isValidTimezone(String timezoneId) {
        try {
            java.time.ZoneId.of(timezoneId);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private String normalizeFsrsSteps(String value, String defaultValue) {
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        String normalized = value.trim();
        try {
            validateOneSteps(normalized, ErrorCode.INVALID_LEARNING_STEPS);
            return normalized;
        } catch (BizException ex) {
            return defaultValue;
        }
    }
}
