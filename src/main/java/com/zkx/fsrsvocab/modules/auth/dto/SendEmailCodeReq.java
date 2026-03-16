package com.zkx.fsrsvocab.modules.auth.dto;

import com.zkx.fsrsvocab.modules.auth.enums.EmailCodePurpose;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
/**
 * SendEmailCodeReq：auth 模块的接口数据结构（请求/响应）。
 * <p>
 * 仅承载数据；字段含义与取值约束在 Controller/Service 的注释中定义。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/auth/dto/SendEmailCodeReq.java`
 */


@Data
public class SendEmailCodeReq {

    @Email(message = "email 格式不正确")
    @NotNull(message = "email 不能为空")


    /** 邮箱地址 */
    private String email;

    @NotNull(message = "purpose 不能为空")


    /** 业务字段 */
    private EmailCodePurpose purpose;
}
