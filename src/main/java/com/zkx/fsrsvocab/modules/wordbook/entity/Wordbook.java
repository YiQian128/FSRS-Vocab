package com.zkx.fsrsvocab.modules.wordbook.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
/**
 * Wordbook：数据库表 `wordbook` 的实体映射。
 * <p>
 * 字段结构以 Flyway 迁移脚本为准；关键状态字段（如 status/due_at）应在 Service 层更新。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/wordbook/entity/Wordbook.java`
 */


@Data
@TableName("wordbook")
public class Wordbook {

    /** 主键 ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;

    private String name;

    private String level;

    private String description;

    /** 创建时间 */
    @TableField("created_at")
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
