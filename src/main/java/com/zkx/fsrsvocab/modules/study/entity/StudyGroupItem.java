package com.zkx.fsrsvocab.modules.study.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
/**
 * StudyGroupItem：数据库表 `study_group_item` 的实体映射。
 * <p>
 * 字段结构以 Flyway 迁移脚本为准；关键状态字段（如 status/due_at）应在 Service 层更新。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/entity/StudyGroupItem.java`
 */


@Data
@TableName("study_group_item")
public class StudyGroupItem {

    /** 主键 ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 学习批次 ID（study_group.id） */
    private Long groupId;

    /** 用户 ID（sys_user.id） */
    private Long userId;

    /** 单词 ID（dict_word.word_id） */
    private Long wordId;

    private Integer orderNo;

    private String itemStatus;

    /** 评分等级（again/hard/good/easy） */
    private Integer grade;

    /** 实际作答/评分时间 */
    private LocalDateTime reviewedAt;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
