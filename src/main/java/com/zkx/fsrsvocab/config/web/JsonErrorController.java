package com.zkx.fsrsvocab.config.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.web.servlet.error.ErrorAttributes;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

import java.util.Arrays;
import java.util.Map;

/**
 * 自定义错误控制器：/error 始终返回 JSON 并强制 Content-Type 为 application/json，
 * 避免异步/转发到 /error 时按 Accept: application/javascript 写响应导致 HttpMessageNotWritableException。
 */
@Controller
public class JsonErrorController implements ErrorController {

    private static final String ERROR_PATH = "/error";

    private final ErrorAttributes errorAttributes;
    private final boolean isDev;

    public JsonErrorController(ErrorAttributes errorAttributes, Environment env) {
        this.errorAttributes = errorAttributes;
        this.isDev = Arrays.asList(env.getActiveProfiles()).contains("dev");
    }

    @RequestMapping(ERROR_PATH)
    @ResponseBody
    @SuppressWarnings("null")
    public ResponseEntity<Map<String, Object>> error(HttpServletRequest request) {
        WebRequest webRequest = new ServletWebRequest(request);
        ErrorAttributeOptions options = isDev
                ? ErrorAttributeOptions.of(
                        ErrorAttributeOptions.Include.MESSAGE,
                        ErrorAttributeOptions.Include.EXCEPTION,
                        ErrorAttributeOptions.Include.BINDING_ERRORS,
                        ErrorAttributeOptions.Include.STACK_TRACE)
                : ErrorAttributeOptions.of(
                        ErrorAttributeOptions.Include.MESSAGE,
                        ErrorAttributeOptions.Include.BINDING_ERRORS);
        Map<String, Object> body = errorAttributes.getErrorAttributes(webRequest, options);
        HttpStatus status = getStatus(request, body);
        return ResponseEntity
                .status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body);
    }

    private static HttpStatus getStatus(HttpServletRequest request, Map<String, Object> body) {
        Integer statusCode = (Integer) body.get("status");
        if (statusCode != null) {
            try {
                return HttpStatus.valueOf(statusCode);
            } catch (IllegalArgumentException ignored) {
                // ignore
            }
        }
        return HttpStatus.INTERNAL_SERVER_ERROR;
    }
}
