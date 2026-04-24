package com.mall.agent.config;

import com.mall.agent.config.properties.MallLlmProperties;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@EnableConfigurationProperties(MallLlmProperties.class)
public class LlmConfig {

    @Bean
    public ChatLanguageModel chatLanguageModel(MallLlmProperties mallLlmProperties) {
        MallLlmProperties.Resolved r = mallLlmProperties.resolveChat();
        MallLlmProperties.Vendor v = r.vendor();
        return OpenAiChatModel.builder()
                .baseUrl(v.getBaseUrl())
                .apiKey(v.getApiKey())
                .modelName(v.getChatModel())
                .temperature(r.temperature())
                .logRequests(r.logRequests())
                .logResponses(r.logResponses())
                .timeout(Duration.ofSeconds(60))
                .build();
    }

    @Bean
    @ConditionalOnProperty(prefix = "mall.llm", name = "embedding-enabled", havingValue = "true")
    public EmbeddingModel embeddingModel(MallLlmProperties mallLlmProperties) {
        MallLlmProperties.Resolved r = mallLlmProperties.resolveEmbedding();
        MallLlmProperties.Vendor v = r.vendor();
        return OpenAiEmbeddingModel.builder()
                .baseUrl(v.getBaseUrl())
                .apiKey(v.getApiKey())
                .modelName(v.getEmbeddingModel())
                .logRequests(r.logRequests())
                .logResponses(r.logResponses())
                .build();
    }
}
