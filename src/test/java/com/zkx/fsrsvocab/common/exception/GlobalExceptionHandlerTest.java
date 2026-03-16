package com.zkx.fsrsvocab.common.exception;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void testHandleNoResourceReturnsJson404() {
        NoResourceFoundException exception =
                new NoResourceFoundException(Objects.requireNonNull(HttpMethod.POST), "api/auth/nickname/change");

        ResponseEntity<ApiResponse<Void>> response = handler.handleNoResource(exception);
        ApiResponse<Void> body = Objects.requireNonNull(response.getBody());

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(MediaType.APPLICATION_JSON, response.getHeaders().getContentType());
        assertNotNull(body);
        assertEquals(40001, body.getCode());
        assertEquals("API not found: api/auth/nickname/change", body.getMessage());
    }
}
