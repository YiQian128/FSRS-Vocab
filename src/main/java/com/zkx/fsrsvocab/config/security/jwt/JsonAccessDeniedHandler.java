package com.zkx.fsrsvocab.config.security.jwt;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zkx.fsrsvocab.common.api.ApiResponse;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
/**
 * JsonAccessDeniedHandler：已认证但无权限（403）时的 JSON 输出。
 * <p>
 * 当用户已通过认证，但访问资源被权限策略拒绝时，由 Spring Security 调用本组件统一返回
 * {@code HTTP 403}，并输出标准 {@link ApiResponse} 错误体。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/config/security/jwt/JsonAccessDeniedHandler.java`
 */


@Component
@RequiredArgsConstructor
public class JsonAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException
    ) throws IOException {

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        ApiResponse<Object> body = ApiResponse.fail(ErrorCode.AUTH_FORBIDDEN);
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
