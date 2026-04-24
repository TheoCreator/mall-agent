package com.mall.agent.mq;

import com.mall.agent.config.RabbitMqConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "spring.rabbitmq", name = "enabled", havingValue = "true")
public class ProductSyncListener {

    /**
     * Async Listener for high-concurrency product updates.
     * Prevents lock contention and isolates the LLM operations strictly in the background.
     */
    @RabbitListener(queues = RabbitMqConfig.PRODUCT_SYNC_QUEUE)
    public void onProductChange(Map<String, Object> productData) {
        log.info("Received incremental product sync event via MQ: {}", productData);
        
        // Architecture Plan Implementation Step:
        // 1. Extract raw product details and required metadata (tenant_id, item_type)
        // 2. Compute vectors via Langchain4j EmbeddingModel (MiniMax API)
        // 3. Perform .add() (Upsert) operation to MilvusEmbeddingStore
    }
}
