package com.zkx.fsrsvocab.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
/**
 * LoginReq：auth 模块的接口数据结构（请求/响应）。
 * <p>
 * 仅承载数据；字段含义与取值约束在 Controller/Service 的注释中定义。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/auth/dto/LoginReq.java`
 */


@Data
public class LoginReq {


    @NotBlank(message = "account 不能为空")


    /** 业务字段 */
    private String account;

    @NotBlank(message = "password 不能为空")


    /** 业务字段 */
    private String password;
}
