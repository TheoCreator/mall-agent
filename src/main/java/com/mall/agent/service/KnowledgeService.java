package com.mall.agent.service;

import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.filter.Filter;
import static dev.langchain4j.store.embedding.filter.MetadataFilterBuilder.metadataKey;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeService {

    private final ObjectProvider<EmbeddingModel> embeddingModel;
    private final EmbeddingStore<TextSegment> productEmbeddingStore;

    /**
     * 混合检索 (Hybrid Search)：基础语义 + 租户隔离 + (商品池白名单限制)
     */
    public String hybridSearchProducts(String query, String tenantId, List<String> allowedProductIds) {
        log.info("Executing Hybrid Search in Milvus for tenant: {}", tenantId);

        EmbeddingModel model = embeddingModel.getIfAvailable();
        if (model == null) {
            log.info("Embedding 未启用 (mall.llm.embedding-enabled=false)，跳过语义检索");
            return "（向量检索未启用，暂无语义商品检索结果。）";
        }

        // 1. 将用户的自然语言查询转换为稠密向量
        Embedding queryEmbedding = model.embed(query).content();

        // 2. 构造底层的 Milvus 标量防御墙 (Metadata Filter)
        Filter tenantFilter = metadataKey("tenant_id").isEqualTo(tenantId);
        Filter typeFilter = metadataKey("item_type").isEqualTo("产品"); // 严格阻断非卖品/赠品
        
        Filter combinedFilter = tenantFilter.and(typeFilter);

        // 如果外部业务接口传了商品池白名单 (如从促销满赠接口返回的必须 ID 列表)，则在库内进行严密过滤查寻
        if (allowedProductIds != null && !allowedProductIds.isEmpty()) {
            Filter idFilter = metadataKey("product_id").isIn(allowedProductIds);
            combinedFilter = combinedFilter.and(idFilter);
            log.info("Applied Strict Promotion ID constraints to Milvus Query.");
        }

        // 3. 构建搜索参数，穿透至 Milvus 集群
        EmbeddingSearchRequest searchRequest = EmbeddingSearchRequest.builder()
                .queryEmbedding(queryEmbedding)
                .filter(combinedFilter)
                .maxResults(4) // 推荐 Top 4 商品
                .minScore(0.7) // 丢弃相关度低的噪音
                .build();

        EmbeddingSearchResult<TextSegment> searchResult = productEmbeddingStore.search(searchRequest);

        // 4. 将高阶检索打捞回的 JSON 商品详情拍平成纯文本，供上游系统(LLM)消费
        return searchResult.matches().stream()
                .map(EmbeddingMatch::embedded)
                .map(TextSegment::text)
                .collect(Collectors.joining("\n---\n"));
    }

    /**
     * 标准 RAG 知识库文档检索 
     */
    public String searchFqa(String query, String userRole) {
        log.info("Retrieving FQA document chunks for role: {}", userRole);
        // 此处同理，用 userRole ('B_CUSTOMER' 或 'ADMIN') 进行 Metadata 过滤防越权
        // 这里省去冗余代码演示，直接采用类似 filter 隔离提取即可
        return "RAG Search Result: [退货政策说明：满足条件七天无缝退货...]";
    }
}
