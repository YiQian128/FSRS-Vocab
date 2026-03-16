package com.zkx.fsrsvocab.modules.auth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
/**
 * UserSettings：数据库表 `user_settings` 的实体映射。
 * <p>
 * 字段结构以 Flyway 迁移脚本为准；关键状态字段（如 status/due_at）应在 Service 层更新。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/auth/entity/UserSettings.java`
 */


@Data
@TableName("user_settings")
public class UserSettings {

    /** 主键 ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户 ID（sys_user.id） */
    @TableField("user_id")
    private Long userId;

    /** 当前词书 ID（用于列表/学习上下文） */
    @TableField("current_wordbook_id")
    private Long currentWordbookId;

    /** 学习批次目标容量/快照值（详见服务注释） */
    @TableField("group_size")
    private Integer groupSize;

    @TableField("voice_preference")
    private String voicePreference;

    /** 学习页面是否自动播放发音 */
    @TableField("auto_play_audio")
    private Integer autoPlayAudio;

    @TableField("learn_mode")
    private String learnMode;

    @TableField("list_page_size")
    private Integer listPageSize;

    @TableField("list_default_view")
    private String listDefaultView;

    @TableField("list_hide_word_default")
    private Integer listHideWordDefault;

    @TableField("list_hide_meaning_default")
    private Integer listHideMeaningDefault;

    @TableField("allow_skip_review")
    private Integer allowSkipReview;

    /** 允许“提前复习”的窗口（分钟） */
    @TableField("learn_ahead_minutes")
    private Integer learnAheadMinutes;

    /** 用户时区（IANA，例如 Asia/Tokyo）；用于统计换日与展示口径 */
    @TableField("timezone_id")
    private String timezoneId;

    /** 业务日换日边界（小时），默认 4：04:00 才算新一天 */
    @TableField("day_start_hour")
    private Integer dayStartHour;

    @TableField("a4_display_mode")
    private String a4DisplayMode;

    @TableField("a4_popup_seconds")
    private Integer a4PopupSeconds;

    @TableField("fsrs_enabled")
    private Integer fsrsEnabled;

    @TableField("fsrs_desired_retention")
    private BigDecimal fsrsDesiredRetention;

    @TableField("fsrs_max_interval_days")
    private Integer fsrsMaxIntervalDays;

    @TableField("fsrs_fuzz_enabled")
    private Integer fsrsFuzzEnabled;

    /** 学习步配置（例如 10m,30m） */
    @TableField("learning_steps")
    private String learningSteps;

    /** 遗忘后的复习步配置（例如 10m） */
    @TableField("relearning_steps")
    private String relearningSteps;

    /** 创建时间 */
    @TableField("created_at")
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
