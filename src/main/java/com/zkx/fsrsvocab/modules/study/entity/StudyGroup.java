package com.zkx.fsrsvocab.modules.study.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
/**
 * StudyGroup：数据库表 `study_group` 的实体映射。
 * <p>
 * 字段结构以 Flyway 迁移脚本为准；关键状态字段（如 status/due_at）应在 Service 层更新。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/entity/StudyGroup.java`
 */


@Data
@TableName("study_group")
public class StudyGroup {

    /** 主键 ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户 ID（sys_user.id） */
    private Long userId;

    /** 词书 ID（wordbook.id） */
    private Long wordbookId;

    private String groupType;

    /** 学习批次目标容量/快照值（详见服务注释） */
    private Integer groupSize;

    /** 状态值（见对应枚举） */
    private String status;

    /** 总数量 */
    private Integer totalCount;

    /** 已完成数量 */
    private Integer doneCount;

    /** 时间戳字段 */
    private LocalDateTime startedAt;

    /** 时间戳字段 */
    private LocalDateTime finishedAt;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
