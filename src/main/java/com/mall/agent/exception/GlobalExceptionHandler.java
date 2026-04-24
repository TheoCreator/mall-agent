package com.mall.agent.exception;

import com.mall.agent.model.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import dev.langchain4j.exception.IllegalConfigurationException; // Example of specific langchain exceptions you might catch

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(SecurityException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ApiResponse<?> handleAuthException(SecurityException e) {
        log.error("Authentication Blocked: {}", e.getMessage());
        return ApiResponse.error(401, e.getMessage());
    }

    // Catch specific LLM Timeout or Rate Limit failures here
    @ExceptionHandler(IllegalConfigurationException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ApiResponse<?> handleLLMFailure(Exception e) {
        log.error("LLM Provider Error", e);
        // Do not leak raw stack traces to the user (per Code Specifications)
        return ApiResponse.error(503, "网络拥堵，请稍后再试");
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiResponse<?> handleGeneralException(Exception e) {
        log.error("Critical System Error", e);
        return ApiResponse.error(500, "系统内部异常");
    }
}
