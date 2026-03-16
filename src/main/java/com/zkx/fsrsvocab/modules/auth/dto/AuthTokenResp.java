package com.zkx.fsrsvocab.modules.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
/**
 * AuthTokenResp：auth 模块的接口数据结构（请求/响应）。
 * <p>
 * 仅承载数据；字段含义与取值约束在 Controller/Service 的注释中定义。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/auth/dto/AuthTokenResp.java`
 */


@Data
@AllArgsConstructor
public class AuthTokenResp {


    /** 业务字段 */
    private String accessToken;


    /** 业务字段 */
    private String tokenType;


    /** 业务字段 */
    private long expiresIn;


    /** 业务字段 */
    private UserProfileResp profile;
}
