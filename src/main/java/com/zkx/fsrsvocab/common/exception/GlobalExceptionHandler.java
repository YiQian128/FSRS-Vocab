package com.zkx.fsrsvocab.common.exception;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String JSON_CONTENT_TYPE = MediaType.APPLICATION_JSON_VALUE;
    private static final String MSG_BAD_JSON = "\u8bf7\u6c42\u4f53 JSON \u4e0d\u53ef\u89e3\u6790";
    private static final String MSG_JSON_ONLY =
            "\u8bf7\u4f7f\u7528 Content-Type: application/json \u5e76\u63d0\u4ea4 JSON \u8bf7\u6c42\u4f53";

    @ExceptionHandler(BizException.class)
    public ResponseEntity<ApiResponse<Void>> handleBiz(BizException ex) {
        return json(ApiResponse.fail(ex.getErrorCode(), ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValid(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(this::fmtFieldError)
                .collect(Collectors.joining("; "));
        return json(ApiResponse.fail(ErrorCode.PARAM_ERROR, msg));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraint(ConstraintViolationException ex) {
        return json(ApiResponse.fail(ErrorCode.PARAM_ERROR, ex.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadJson(HttpMessageNotReadableException ex) {
        return json(ApiResponse.fail(ErrorCode.PARAM_ERROR, MSG_BAD_JSON));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex) {
        log.warn("Unsupported Content-Type: {}", ex.getContentType());
        return json(ApiResponse.fail(ErrorCode.PARAM_ERROR, MSG_JSON_ONLY));
    }

    @ExceptionHandler(AsyncRequestNotUsableException.class)
    public ResponseEntity<ApiResponse<Void>> handleAsyncRequestNotUsable(AsyncRequestNotUsableException ex) {
        if (log.isDebugEnabled()) {
            log.debug("Client aborted or connection closed: {}", ex.getMessage());
        }
        return json(ApiResponse.fail(ErrorCode.SYSTEM_ERROR));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoResource(NoResourceFoundException ex) {
        String resourcePath = ex.getResourcePath();
        log.warn("No handler or static resource found for path={}", resourcePath);
        return new ResponseEntity<>(
                ApiResponse.fail(ErrorCode.PARAM_ERROR, "API not found: " + resourcePath),
                jsonHeaders(),
                HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleOther(Exception ex) {
        log.error("Unhandled exception", ex);
        return json(ApiResponse.fail(ErrorCode.SYSTEM_ERROR));
    }

    private static ResponseEntity<ApiResponse<Void>> json(ApiResponse<Void> body) {
        return new ResponseEntity<>(body, jsonHeaders(), HttpStatus.OK);
    }

    private static HttpHeaders jsonHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_TYPE, JSON_CONTENT_TYPE);
        return headers;
    }

    private String fmtFieldError(FieldError error) {
        return error.getField() + ": " + (error.getDefaultMessage() == null ? "invalid" : error.getDefaultMessage());
    }
}
