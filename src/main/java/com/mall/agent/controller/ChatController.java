package com.mall.agent.controller;

import com.mall.agent.model.ApiResponse;
import com.mall.agent.model.ChatRequest;
import com.mall.agent.service.MallAssistant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ChatController {

    private final MallAssistant mallAssistant;

    @PostMapping("/chat")
    public ApiResponse<String> chat(@RequestBody ChatRequest request) {
        log.info("Receiving chat request: User={}, Tenant={}, Msg={}", 
                 request.getUserId(), request.getTenantId(), request.getMessage());
        
        // 拼接严密的内存沙盒 Key
        String sessionId = request.getTenantId() + "_u_" + request.getUserId();
        
        try {
            // 此处线程将阻塞等待 LangChain4j 流转（意图分发 -> Tool -> RAG -> 生成结果）
            String answer = mallAssistant.chat(sessionId, request.getMessage(), request.getTenantId());
            return ApiResponse.success(answer);
        } catch (Exception e) {
            log.error("Chat Error", e);
            throw e; // 抛出异常由全局 GlobalExceptionHandler 接管屏蔽堆栈
        }
    }
}
