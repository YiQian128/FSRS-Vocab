package com.zkx.fsrsvocab.config.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;

/**
 * 将 Accept 含 application/javascript 或 text/javascript 的请求改为接受 application/json，
 * 避免 SockJS/XHR 等请求在错误处理时用 application/javascript 写响应导致 HttpMessageNotWritableException。
 * 挂到 Security 链最前，保证包括错误转发在内的所有请求都经过改写。
 */
public class AcceptJsonFilter extends OncePerRequestFilter {

    private static final String ACCEPT_JSON = "application/json";
    private static final String ACCEPT_JSON_UTF8 = "application/json;charset=UTF-8";

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {
        String accept = request.getHeader("Accept");
        if (accept != null && (accept.contains("application/javascript") || accept.contains("text/javascript"))) {
            request = new AcceptOverrideRequest(request);
            // 同时强制响应用 JSON（含 charset），避免 error include 时仍按 application/javascript 写导致 No converter
            response.setContentType(ACCEPT_JSON_UTF8);
        }
        filterChain.doFilter(request, response);
    }

    private static final class AcceptOverrideRequest extends HttpServletRequestWrapper {

        AcceptOverrideRequest(HttpServletRequest request) {
            super(request);
        }

        @Override
        public String getHeader(String name) {
            if ("Accept".equalsIgnoreCase(name)) {
                return ACCEPT_JSON;
            }
            return super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if ("Accept".equalsIgnoreCase(name)) {
                return Collections.enumeration(Collections.singletonList(ACCEPT_JSON));
            }
            return super.getHeaders(name);
        }
    }
}
