package com.mall.agent.config;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import dev.langchain4j.store.embedding.milvus.MilvusEmbeddingStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class VectorStoreConfig {

    @Value("${milvus.host:localhost}")
    private String host;

    @Value("${milvus.port:19530}")
    private Integer port;

    @Value("${milvus.collection.product:product_vector}")
    private String productCollection;

    /**
     * 未启用 Milvus 时使用内存实现，避免 gRPC 连不上导致整个 Spring 上下文启动失败。
     */
    @Bean
    @ConditionalOnProperty(name = "mall.milvus.enabled", havingValue = "false", matchIfMissing = true)
    public EmbeddingStore<TextSegment> productEmbeddingStore() {
        return new InMemoryEmbeddingStore<>();
    }

    @Bean
    @ConditionalOnProperty(name = "mall.milvus.enabled", havingValue = "true")
    public EmbeddingStore<TextSegment> productMilvusEmbeddingStore() {
        return MilvusEmbeddingStore.builder()
                .host(host)
                .port(port)
                .collectionName(productCollection)
                .dimension(1536)
                .retrieveEmbeddingsOnSearch(true)
                .build();
    }
}
