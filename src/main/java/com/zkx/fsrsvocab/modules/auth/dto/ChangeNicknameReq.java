package com.zkx.fsrsvocab.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ChangeNicknameReq {

    @NotBlank(message = "newNickname 不能为空")
    @Size(min = 2, max = 50, message = "newNickname 长度 2~50")
    private String newNickname;
}
