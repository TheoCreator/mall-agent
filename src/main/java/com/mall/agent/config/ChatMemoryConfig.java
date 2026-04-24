package com.mall.agent.config;

import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatMemoryConfig {

    @Bean
    public ChatMemoryProvider chatMemoryProvider() {
        return memoryId -> {
            // MemoryId 我们在控制器传入的是 tenantId_userId
            // 架构设计中的：VIP 动态升降热缓冲区机制
            
            // TODO: 第一版暂时本地内存顶替验证链路，后续无缝切换为 RedisChatMemoryStore，并设置 12 小时 TTL 过期
            int dynamicWindowSize = 10; // 5问答回合
            
            return MessageWindowChatMemory.builder()
                    .id(memoryId)
                    .maxMessages(dynamicWindowSize)
                    .build();
        };
    }
}
