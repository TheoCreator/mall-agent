package com.mall.agent.service;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.loader.FileSystemDocumentLoader;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.nio.file.Paths;

@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeBaseLoader {

    private final ObjectProvider<EmbeddingModel> embeddingModel;
    private final EmbeddingStore<TextSegment> productEmbeddingStore;

    /**
     * 供系统初始化或定时任务触发。
     * 读取业务部门交付的离线 Markdown/PDF 手册，清洗文本并切片推入进 Milvus 集群完成 RAG 化。
     */
    public void ingestOfflineDocuments() {
        EmbeddingModel model = embeddingModel.getIfAvailable();
        if (model == null) {
            log.info("Embedding 未启用，跳过离线文档灌库");
            return;
        }

        log.info("Starting Offline FQA Documents ingestion pipeline...");
        Path docPath = Paths.get("src/main/resources/knowledge_base/business_guide.md");
        
        try {
            // 解析读取原版文件 (支持 ApachePdfBoxDocumentParser 读取 PDF 等格式)
            Document document = FileSystemDocumentLoader.loadDocument(docPath);
            
            // 组装并唤醒灌库器: [Text 切片器] -> [调用 MiniMax 向量化计算] -> [向 Milvus 网络推流]
            EmbeddingStoreIngestor ingestor = EmbeddingStoreIngestor.builder()
                    // 采取递归平滑防断章切割策略：每切片含 500 个字元，且两两首尾重叠 50 个字保持业务语义连贯
                    .documentSplitter(DocumentSplitters.recursive(500, 50)) 
                    .embeddingModel(model)
                    .embeddingStore(productEmbeddingStore)
                    .build();
            
            ingestor.ingest(document);
            log.info("Successfully vectorized and ingested massive document chunks into Milvus DB!");
        } catch (Exception e) {
            log.warn("Failed to load or parse documents (Ensure the business_guide.md exists in resources!) - {}", e.getMessage());
        }
    }
}
