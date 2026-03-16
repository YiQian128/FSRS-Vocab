package com.zkx.fsrsvocab.modules.words.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
/**
 * UserWordState：数据库表 `user_word_state` 的实体映射。
 * <p>
 * 字段结构以 Flyway 迁移脚本为准；关键状态字段（如 status/due_at）应在 Service 层更新。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/words/entity/UserWordState.java`
 */


@Data
@TableName("user_word_state")
public class UserWordState {

    /** 主键 ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户 ID（sys_user.id） */
    @TableField("user_id")
    private Long userId;

    /** 单词 ID（dict_word.word_id） */
    @TableField("word_id")
    private Long wordId;

    /** 状态值（见对应枚举） */
    private String status;

    private String note;

    /** FSRS 卡片状态（JSON） */
    @TableField("fsrs_state")
    private String fsrsState;

    /** 到期时间（用于判断是否应出题） */
    @TableField("due_at")
    private LocalDateTime dueAt;

    @TableField("last_grade")
    private Integer lastGrade;

    /** 时间戳字段 */
    @TableField("last_reviewed_at")
    private LocalDateTime lastReviewedAt;

    /** 时间戳字段 */
    @TableField("learned_at")
    private LocalDateTime learnedAt;

    /** 创建时间 */
    @TableField("created_at")
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
