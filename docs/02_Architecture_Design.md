# 02 技术架构设计文档 (Mall-Agent)

## 1. 物理部署与通信网络架构
本系统从传统体系切割出去作为解耦微服务落地，其基盘建立于一套独立的 Spring Boot 3 生命周期上。
*   **通信主干**：商城原有环境（Spring Cloud/SSM）通过加密签名算法的 HTTP(s) 直接与 Agent 对接。
*   **大模型云端**：LangChain4j 桥接至 MiniMax API。使用 `OpenAiChatModel` 实现 OpenAI 协议的无缝接入。

## 2. 内部逻辑与时序交互拓扑流 (含混合检索机制)
```mermaid
graph TD
    UserApp[业务请求方: 经销商/后台] -->|HTTP鉴权| GatewayController(Agent Spring 控制器)

subgraph Mall-Agent 应用内部体系
GatewayController --> MemoryStore[(会话/频控池 - Redis)]
MemoryStore --> Router[LLM 多模意图路由处理]
Router -->|"意图: 找实物商品"| Embedding[MiniMax Embedding]
Router -->|"意图: 怎么用这系统"| RAG[FQA 文档召回层]
Router -->|"意图: 满赠满减/参与活动"| Functions[@Tool Function 执行器]
end

Functions -->|"HTTP调回主服务 索要【该活动的可用货品 ID 列表】与【金额差】"| MallSystem[原 B2B 商城系统 API]
MallSystem -.->|"返回: 差$200 + [ID_1, ID_3]"| Functions

Functions -->|"拿着 ID 列表去查商品库 (Hybrid Search)"| Milvus
Embedding -->|常规查相似商品| Milvus[(Milvus 向量集群)]
RAG -->|根据分类身份查知识库| Milvus

Milvus -.->|"仅返回可售产品/合法活动商品"| PromptEnrichment[Prompt 增强层]
PromptEnrichment -->|携带完备提示词| LLM[MiniMax 生成服务]
LLM -->|精炼汇总回复| GatewayController
```

> **补充说明**：Embeddings 与 Chat 的分工、向量库返回的「文本块」长什么样、以及「检索 → Tool → 再 Chat」的逐步输入输出，见同目录 **`08_RAG_Embedding_and_LLM_Pipeline.md`**（避免与本节部署拓扑重复展开）。

## 3. 面向百万级商品的秒级同步响应策略
传统企业内商品改价、下架极为随意与频繁。若全量重建向量势必压垮存储。
*   **基于 MQ 的增量处理 (无锁化更新)**：
    1. 商城侧商品 `update/insert` 发生时，发送 Topic JSON 消息至统一 `RabbitMQ`。
    2. Agent 框架中构建一个永久激活的 Listener，拦截到消息后即刻通过 `Embedding Model` 计算特征，以 **`Upsert`**（存在覆盖，无则新添） 策略灌入 Milvus 对应的 ID 之下。
    3. **机制说明**：与 MySQL 传统的表锁或行锁阻塞读写的逻辑完全不同，Milvus 等现代向量库采用类似 LSM-Tree 的段（Segment）追加写入（Append-only）机制。写入或更新单个向量时，系统只会在内存增量段中 Append 一条新记录并打上更高的时间戳版本号，后台再异步进行 Compaction 合并。这意味着**更新单条商品向量绝对不会导致锁库锁表，更不会阻塞前台其他用户（甚至包括改商品本身）的查询操作**，真正做到耗时极低且线上零卡顿。

## 4. 复杂促销 Tool Calling 与“混合检索”设计规范
针对极其复杂的重度促销（满赠、换购、多阶梯满减）：
*   声明 Java 实体函数如 `@Tool("获取某满赠活动的剩余距离与可用商品池集")`。
*   当用户要求“我要参加送维C的满赠”时，Agent 请求商城侧封装的接口。**交互接口示例如下**：
    *   **Agent Request (POST)**:
        ```json
        {
          "userId": "u_9527",
          "tenantId": "t_001",
          "intentPromotionId": "act_888" 
        }
        ```
    *   **Mall System Response (JSON)**:
        ```json
        {
          "code": 200,
          "data": {
            "promotionName": "满5000送维C凝胶",
            "gapAmount": 214.50,
            "availableProductIds": ["P1001", "P1005", "P1029"] 
          }
        }
        ```
*   获取到上述 `availableProductIds` 和 `gapAmount` 后，大模型利用这些 ID 对 Milvus 进行 **混合检索 (Hybrid Retrieval)**。系统底层构造一个强制标量过滤器：`expr="product_id in ['P1001', 'P1005', 'P1029']"`，然后结合文本特征向量去检索。大模型依据返回结果拼装话术：“您还差 214.50 元即可获赠维C，我为您推荐以下符合该活动的凑单商品：...”，这确保找出来的货**100%符合活动规则！**

## 5. 多租户与业务类型的 Metadata 拦截屏障
Milvus 的 Schema 层面必须额外装载 `store_id`、`tenant_id`、`item_type`（产品/赠品/物料） 等 Metadata。
*   查询必带隔离墙：`expr="tenant_id == '123'"` 物理抛弃越权资料。
*   自动剥离非卖品：日常找货时强制挂载条件 `and item_type == '产品'`，确保大模型无论怎么搜索发散，都不会把“内部物料”或“赠品非卖品”作为交易商品推给前台用户引发业务客诉。
