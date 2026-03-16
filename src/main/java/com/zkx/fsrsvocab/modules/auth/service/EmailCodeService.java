package com.zkx.fsrsvocab.modules.auth.service;

import com.zkx.fsrsvocab.modules.auth.enums.EmailCodePurpose;
/**
 * EmailCodeService：应用基础组件。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/auth/service/EmailCodeService.java`
 */


public interface EmailCodeService {


    void sendCode(String email, EmailCodePurpose purpose, String requestIp, String requestUa);


    void verifyAndConsume(String email, EmailCodePurpose purpose, String code);
}
