package com.mall.agent.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.util.StringUtils;

@Slf4j
@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Value("${mall.auth.app-key:mall-agent-debug-key}")
    private String expectedAppKey;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String appKey = request.getHeader("x-mall-app-key");
        String timestampSign = request.getHeader("x-timestamp-sign");

        if (!StringUtils.hasText(appKey) || !expectedAppKey.equals(appKey)) {
            log.warn("Blocked request: Invalid or missing AppKey");
            throw new SecurityException("Unauthorized: Invalid AppKey");
        }

        if (!StringUtils.hasText(timestampSign)) {
            log.warn("Blocked request: Missing Signature timestamp");
            throw new SecurityException("Unauthorized: Missing Signature");
        }

        // TODO: Implement the actual SHA-256 or RSA signature validation here
        // Example: boolean isValid = SignUtil.verify(appKey, timestampSign, appSecret);
        
        return true;
    }
}
