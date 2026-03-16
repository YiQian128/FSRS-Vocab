package com.zkx.fsrsvocab.config.security.jwt;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zkx.fsrsvocab.common.api.ApiResponse;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
/**
 * JsonAuthenticationEntryPoint：未认证（401）时的 JSON 输出。
 * <p>
 * 当请求未携带/携带无效 JWT 导致认证失败时，由 Spring Security 调用本组件统一返回
 * {@code HTTP 401}，并输出标准 {@link ApiResponse} 错误体。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/config/security/jwt/JsonAuthenticationEntryPoint.java`
 */


@Component
@RequiredArgsConstructor
public class JsonAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException {

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        ApiResponse<Object> body = ApiResponse.fail(ErrorCode.AUTH_UNAUTHORIZED);
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
