package com.mall.agent.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 多厂商 LLM 切换：通过 {@code mall.llm.provider} 选择 {@code kimi} 或 {@code minimax}，
 * 各自使用独立的 base-url、api-key 与模型名（OpenAI 兼容协议）。
 */
@Data
@ConfigurationProperties(prefix = "mall.llm")
public class MallLlmProperties {

    /**
     * {@code kimi}（Moonshot 国内）或 {@code minimax}。也可用环境变量 {@code MALL_LLM_PROVIDER} 覆盖。
     */
    private String provider = "kimi";

    /**
     * 向量（Embedding）使用的厂商，空则与 {@link #provider} 相同。
     * Kimi 测试 Key 常未开通 /v1/embeddings，可设为 {@code minimax} 仅用 MiniMax 做向量，对话仍走 Kimi。
     */
    private String embeddingProvider;

    /**
     * 是否注册 {@link dev.langchain4j.model.embedding.EmbeddingModel} 并启用 LangChain4j 自动 RAG（ContentRetriever）。
     * 为 false 时不调用任何 Embedding API，对话仅走 Kimi；{@link #embeddingProvider} 与 minimax 向量配置在此情况下不参与。
     */
    private boolean embeddingEnabled = false;

    private Double temperature = 0.3;
    private Boolean logRequests = true;
    private Boolean logResponses = true;

    private Vendor kimi = new Vendor();
    private Vendor minimax = new Vendor();

    @Data
    public static class Vendor {
        private String baseUrl;
        private String apiKey;
        private String chatModel;
        private String embeddingModel;
    }

    public Resolved resolveChat() {
        String p = normalizeProvider(provider);
        Vendor v = vendorFor(p);
        requireEndpoint(v, p);
        if (v.getChatModel() == null || v.getChatModel().isBlank()) {
            throw new IllegalStateException("mall.llm." + p + ".chat-model 未配置");
        }
        return new Resolved(p, v, temperature, logRequests, logResponses);
    }

    public Resolved resolveEmbedding() {
        String p = embeddingProvider == null || embeddingProvider.isBlank()
                ? normalizeProvider(provider)
                : normalizeProvider(embeddingProvider);
        Vendor v = vendorFor(p);
        requireEndpoint(v, p);
        if (v.getEmbeddingModel() == null || v.getEmbeddingModel().isBlank()) {
            throw new IllegalStateException("mall.llm." + p + ".embedding-model 未配置");
        }
        return new Resolved(p, v, temperature, logRequests, logResponses);
    }

    private static String normalizeProvider(String raw) {
        if (raw == null || raw.isBlank()) {
            return "kimi";
        }
        return raw.trim().toLowerCase();
    }

    private Vendor vendorFor(String p) {
        return switch (p) {
            case "kimi" -> kimi;
            case "minimax" -> minimax;
            default -> throw new IllegalStateException(
                    "mall.llm 厂商必须是 kimi 或 minimax，当前为: " + p);
        };
    }

    private void requireEndpoint(Vendor v, String p) {
        if (v.getBaseUrl() == null || v.getBaseUrl().isBlank()) {
            throw new IllegalStateException("mall.llm." + p + ".base-url 未配置");
        }
        if (v.getApiKey() == null || v.getApiKey().isBlank()) {
            throw new IllegalStateException(
                    "mall.llm." + p + ".api-key 未配置（可设置环境变量 KIMI_API_KEY / MINIMAX_API_KEY）");
        }
    }

    public record Resolved(
            String providerId,
            Vendor vendor,
            Double temperature,
            Boolean logRequests,
            Boolean logResponses
    ) {}
}
