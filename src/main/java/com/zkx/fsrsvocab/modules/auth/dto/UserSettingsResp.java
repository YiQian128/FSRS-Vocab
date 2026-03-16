package com.zkx.fsrsvocab.modules.auth.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * UserSettingsResp：用户设置响应DTO
 * <p>
 * 用于返回用户的所有设置信息
 */
@Data
public class UserSettingsResp {

    /** 当前词书 ID */
    private Long currentWordbookId;

    /** 学习批次大小 */
    private Integer groupSize;

    /** 发音偏好 */
    private String voicePreference;
    private Integer autoPlayAudio;

    /** 学习模式 */
    private String learnMode;

    /** 列表每页大小 */
    private Integer listPageSize;

    /** 列表默认视图 */
    private String listDefaultView;

    /** 列表默认隐藏单词 */
    private Integer listHideWordDefault;

    /** 列表默认隐藏释义 */
    private Integer listHideMeaningDefault;

    /** 允许跳过复习 */
    private Integer allowSkipReview;

    /** 提前学习窗口（分钟） */
    private Integer learnAheadMinutes;

    /** 用户时区 */
    private String timezoneId;

    /** 换日边界小时 */
    private Integer dayStartHour;

    /** A4显示模式 */
    private String a4DisplayMode;

    /** A4弹窗秒数 */
    private Integer a4PopupSeconds;

    /** FSRS是否启用 */
    private Integer fsrsEnabled;

    /** FSRS目标保留率 */
    private BigDecimal fsrsDesiredRetention;

    /** FSRS最大间隔天数 */
    private Integer fsrsMaxIntervalDays;

    /** FSRS模糊化是否启用 */
    private Integer fsrsFuzzEnabled;

    /** 学习步骤 */
    private String learningSteps;

    /** 重学步骤 */
    private String relearningSteps;

    public UserSettingsResp(Long currentWordbookId, Integer groupSize, String voicePreference, Integer autoPlayAudio, String learnMode,
                            Integer listPageSize, String listDefaultView, Integer listHideWordDefault, Integer listHideMeaningDefault,
                            Integer allowSkipReview, Integer learnAheadMinutes, String timezoneId, Integer dayStartHour,
                            String a4DisplayMode, Integer a4PopupSeconds, Integer fsrsEnabled,
                            BigDecimal fsrsDesiredRetention, Integer fsrsMaxIntervalDays, Integer fsrsFuzzEnabled,
                            String learningSteps, String relearningSteps) {
        this.currentWordbookId = currentWordbookId;
        this.groupSize = groupSize;
        this.voicePreference = voicePreference;
        this.autoPlayAudio = autoPlayAudio;
        this.learnMode = learnMode;
        this.listPageSize = listPageSize;
        this.listDefaultView = listDefaultView;
        this.listHideWordDefault = listHideWordDefault;
        this.listHideMeaningDefault = listHideMeaningDefault;
        this.allowSkipReview = allowSkipReview;
        this.learnAheadMinutes = learnAheadMinutes;
        this.timezoneId = timezoneId;
        this.dayStartHour = dayStartHour;
        this.a4DisplayMode = a4DisplayMode;
        this.a4PopupSeconds = a4PopupSeconds;
        this.fsrsEnabled = fsrsEnabled;
        this.fsrsDesiredRetention = fsrsDesiredRetention;
        this.fsrsMaxIntervalDays = fsrsMaxIntervalDays;
        this.fsrsFuzzEnabled = fsrsFuzzEnabled;
        this.learningSteps = learningSteps;
        this.relearningSteps = relearningSteps;
    }
}
