package com.zkx.fsrsvocab.modules.auth.enums;

import lombok.Getter;
/**
 * EmailCodePurpose：auth 模块的枚举定义。
 * <p>
 * 用于限定取值范围并与数据库/前端保持一致。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/auth/enums/EmailCodePurpose.java`
 */


@Getter
public enum EmailCodePurpose {


    REGISTER,


    RESET_PWD,


    CHANGE_PWD,


    CHANGE_EMAIL
}
