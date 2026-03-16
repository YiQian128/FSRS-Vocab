package com.zkx.fsrsvocab.modules.auth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * SysUser：数据库表 `sys_user` 的实体映射。
 * <p>
 * 字段结构以 Flyway 迁移脚本为准；关键状态字段（如 status/due_at）应在 Service 层更新。
 * <p>
 * 源码位置：`src/main/java/com/zkx/fsrsvocab/modules/auth/entity/SysUser.java`
 */

@Data
@TableName("sys_user")
public class SysUser {

    /** 主键 ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 邮箱地址 */
    private String email;

    private String nickname;

    /** 密码哈希（BCrypt） */
    @TableField("password_hash")
    private String passwordHash;

    @TableField("email_verified")
    private Integer emailVerified;

    /** 时间戳字段 */
    @TableField("nickname_changed_at")
    private LocalDateTime nicknameChangedAt;

    /** 密码版本号，用于令牌失效控制 */
    @TableField("password_version")
    private Integer passwordVersion;

    /** 状态值（见对应枚举） */
    private Integer status;

    /** 创建时间 */
    @TableField("created_at")
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
