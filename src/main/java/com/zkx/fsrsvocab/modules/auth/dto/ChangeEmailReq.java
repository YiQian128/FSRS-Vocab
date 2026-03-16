package com.zkx.fsrsvocab.modules.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ChangeEmailReq {

    @Email(message = "newEmail 格式不正确")
    @NotBlank(message = "newEmail 不能为空")
    private String newEmail;

    @NotBlank(message = "code 不能为空")
    @Size(min = 4, max = 10, message = "code 长度不正确")
    private String code;
}
