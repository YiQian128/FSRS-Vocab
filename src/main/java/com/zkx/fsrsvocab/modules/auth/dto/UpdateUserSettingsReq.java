package com.zkx.fsrsvocab.modules.auth.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * UpdateUserSettingsReq：更新用户设置请求DTO
 * <p>
 * 支持部分更新，所有字段都是可选的
 */
@Data
public class UpdateUserSettingsReq {

    @Positive
    private Long currentWordbookId;

    @Min(1)
    @Max(200)
    private Integer groupSize;

    @Size(max = 16)
    private String voicePreference;

    @Min(0)
    @Max(1)
    private Integer autoPlayAudio;

    @Size(max = 16)
    private String learnMode;

    @Min(10)
    @Max(200)
    private Integer listPageSize;

    @Size(max = 32)
    private String listDefaultView;

    @Min(0)
    @Max(1)
    private Integer listHideWordDefault;

    @Min(0)
    @Max(1)
    private Integer listHideMeaningDefault;

    @Min(0)
    @Max(1)
    private Integer allowSkipReview;

    @Min(0)
    @Max(60)
    private Integer learnAheadMinutes;

    @Size(max = 16)
    private String a4DisplayMode;

    @Min(1)
    @Max(60)
    private Integer a4PopupSeconds;

    @Min(0)
    @Max(1)
    private Integer fsrsEnabled;

    @DecimalMin("0.80")
    @DecimalMax("0.95")
    private Double fsrsDesiredRetention;

    @Min(1)
    @Max(36500)
    private Integer fsrsMaxIntervalDays;

    @Min(0)
    @Max(1)
    private Integer fsrsFuzzEnabled;

    @Size(max = 64)
    @Pattern(
            regexp = "^\\s*$|^\\s*\\d+\\s*[smhdSMHD]\\s*(,\\s*\\d+\\s*[smhdSMHD]\\s*)*$",
            message = "steps 格式示例：10m,30m,12h"
    )
    private String learningSteps;

    @Size(max = 64)
    @Pattern(
            regexp = "^\\s*$|^\\s*\\d+\\s*[smhdSMHD]\\s*(,\\s*\\d+\\s*[smhdSMHD]\\s*)*$",
            message = "steps 格式示例：10m,30m,12h"
    )
    private String relearningSteps;

    @Size(max = 64)
    private String timezoneId;

    @Min(0)
    @Max(12)
    private Integer dayStartHour;
}
