package com.zkx.fsrsvocab.modules.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
/**
 * ResetPwdReq：auth 模块的接口数据结构（请求/响应）。
 * <p>
 * 仅承载数据；字段含义与取值约束在 Controller/Service 的注释中定义。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/auth/dto/ResetPwdReq.java`
 */


@Data
public class ResetPwdReq {

    @Email(message = "email 格式不正确")
    @NotBlank(message = "email 不能为空")


    /** 邮箱地址 */
    private String email;

    @NotBlank(message = "code 不能为空")


    /** 业务字段 */
    private String code;

    @NotBlank(message = "newPassword 不能为空")
    @Size(min = 8, max = 72, message = "newPassword 长度 8~72")


    /** 业务字段 */
    private String newPassword;
}
