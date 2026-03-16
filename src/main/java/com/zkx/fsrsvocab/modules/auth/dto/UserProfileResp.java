package com.zkx.fsrsvocab.modules.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
/**
 * UserProfileResp：auth 模块的接口数据结构（请求/响应）。
 * <p>
 * 仅承载数据；字段含义与取值约束在 Controller/Service 的注释中定义。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/auth/dto/UserProfileResp.java`
 */


@Data
@AllArgsConstructor
public class UserProfileResp {


    /** 用户 ID（sys_user.id） */
    private Long userId;


    /** 邮箱地址 */
    private String email;


    /** 业务字段 */
    private String nickname;
}
