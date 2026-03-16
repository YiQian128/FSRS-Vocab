package com.zkx.fsrsvocab.modules.study.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
/**
 * UserDailyStats：数据库表 `user_daily_stats` 的实体映射。
 * <p>
 * 字段结构以 Flyway 迁移脚本为准；关键状态字段（如 status/due_at）应在 Service 层更新。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/entity/UserDailyStats.java`
 */


@Data
@TableName("user_daily_stats")
public class UserDailyStats {

    /** 主键 ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户 ID（sys_user.id） */
    private Long userId;

    private LocalDate statDate;

    private Integer newDone;

    private Integer reviewDone;

    /** 计数字段 */
    private Integer againCount;

    /** 计数字段 */
    private Integer hardCount;

    /** 计数字段 */
    private Integer goodCount;

    /** 计数字段 */
    private Integer easyCount;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
