package com.zkx.fsrsvocab.modules.study.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
/**
 * ReviewLog：数据库表 `review_log` 的实体映射。
 * <p>
 * 字段结构以 Flyway 迁移脚本为准；关键状态字段（如 status/due_at）应在 Service 层更新。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/entity/ReviewLog.java`
 */


@Data
@TableName("review_log")
public class ReviewLog {

    /** 主键 ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户 ID（sys_user.id） */
    private Long userId;

    /** 单词 ID（dict_word.word_id） */
    private Long wordId;

    /** 学习批次 ID（study_group.id） */
    private Long groupId;

    /** 客户端请求幂等标识（同一请求重复提交应重放响应） */
    private String requestId;

    private Integer rating;

    /** 实际作答/评分时间 */
    private LocalDateTime reviewedAt;

    /**
     * 该次调度计算得到的到期时间（DB DATETIME=UTC 语义）。
     * <p>用于幂等回放：避免依赖 cardJson 的可解析性，也避免回退到当前 user_word_state.due_at 导致历史不一致。
     */
    @TableField("due_at_utc")
    private LocalDateTime dueAtUtc;

    private String prevStatus;

    private String nextStatus;

    private String cardJson;

    private String reviewLogJson;

    private String responseJson;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
