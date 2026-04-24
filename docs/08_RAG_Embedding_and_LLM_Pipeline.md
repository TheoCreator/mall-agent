# 08 RAG、Embedding 与 LLM 协作流程说明 (Mall-Agent)

本文档说明：**用户问题如何变成向量、向量库返回什么、文本块长什么样、如何与 Kimi 对话及 Tool/SaaS 调用衔接**。  
更偏「概念与时序」；物理部署与 Milvus 混合检索策略见 `02_Architecture_Design.md`；对外 HTTP 联调见 `07_API_Integration_Spec.md`。

---

## 1. 「文本块」(Text Segment / Chunk) 长什么样？

向量库里 **每条记录** 通常包含三部分（概念上）：

1. **向量**：浮点数数组（如 128/1536 维），用于相似度检索，**不直接给最终用户看**。  
2. **文本块**：入库时与向量绑在一起的 **可读正文**，检索时 **原样取出**，供拼进 Prompt。  
3. **元数据 (Metadata)**：租户、商品 ID、文档章节等，用于过滤（如 `tenant_id`、活动商品白名单）。

### 1.1 商品知识示例（偏结构化描述）

入库时可能对某 SKU 切成一段可检索文本，形态类似：

```text
【产品】汤臣倍健液体钙软胶囊 200粒
product_id: P1001 | tenant_id: VIP_GROUP_A | item_type: 产品
功效与人群: 钙补充，适合中老年人日常补钙需求。
价格带: 低单价凑单友好；可参与满赠活动时需以活动池为准。
```

检索命中后，**进入 Prompt 的往往是上面这一整段（或 Top-K 多段拼接）**，而不是向量数字。

### 1.2 制度/FAQ 文档示例（偏段落节选）

```text
【发货与满赠】单笔订单实付满 5000 元可获赠维C礼盒；赠品可能分开发货；
与主品相关的满减规则以活动页说明为准，不与其他赠品叠加时见活动细则。
metadata: doc=business_guide.md | section=promotion_faq | role=B_CUSTOMER
```

模型看到的是 **自然语言片段**；**相似度分数** 多在业务侧用于排序截断（Top-K），可选是否写入 Prompt（一般只传文本）。

---

## 2. 端到端流程总览（RAG + 可选 Tool/SaaS）

说明当前实现中的两类路径：

- **自动 RAG**（LangChain4j `ContentRetriever`）：需 `mall.llm.embedding-enabled=true` 且存在 `EmbeddingModel` + `EmbeddingStore`。  
- **工具内语义检索**（如 `KnowledgeService.hybridSearchProducts`）：仅在启用 Embedding 时才会执行 embed + 查库；关闭后工具返回固定提示，不访问向量接口。

```mermaid
flowchart LR
  U[用户问题] --> E[Embeddings API\n文本 → 查询向量]
  E --> V[向量库检索\n按相似度取 Top-K]
  V --> T[文本块 + metadata]
  T --> C1[Chat 第 1 轮\n问题 + 可选检索上下文]
  C1 --> D{需要调 SaaS / Tool?}
  D -->|否| R[自然语言回复]
  D -->|是| S[后端执行 Tool\nHTTP 调商城等]
  S --> C2[Chat 第 2 轮\n问题 + 检索 + 工具结果]
  C2 --> R2[统一自然语言回复]
```

---

## 3. 分步说明：每步做什么、调什么、输入输出

### 3.1 仅「语义检索 + 回答」（无 Tool）

| 步骤 | 动作 | 典型调用 | 输入 | 输出 |
|------|------|----------|------|------|
| ① | 查询向量化 | **Embeddings API**（与 Chat 同厂商时仍用同一平台 Key，路径多为 `/v1/embeddings`） | 用户当前问题文本 | **查询向量**（浮点数组） |
| ② | 相似度检索 | **向量数据库**（如 Milvus / 内存 `EmbeddingStore`） | 查询向量 + 标量过滤（租户等） | **Top-K 条记录**：每条含 **相似度分数**、**文本块**、metadata |
| ③ | 生成答复 | **Chat API**（如 Kimi `/v1/chat/completions`） | System + **检索到的文本块（拼接）** + 用户问题 | **最终自然语言回复** |

**向量库对 LLM 的价值**：把 ② 里取出的 **文本块** 作为「参考资料」塞进 ③；**不是**把向量数组当作文本喂给模型。

**API 次数（理想单轮）**：1 次 Embeddings + 1 次 Chat；② 为向量库/SDK，不计入大模型 Chat 次数。

### 3.2 再加「JSON/参数调 SaaS」与「统一回复」（Tool / Function Calling）

| 步骤 | 动作 | 调用 | 输入 | 输出 |
|------|------|------|------|------|
| ①② | 同上文（可选：无 RAG 则跳过） | Embeddings + 向量库 | 同上文 | 文本块列表 |
| ③ | 模型决定是否调工具 | **Chat** | 问题 + 规则 + 可选 ①② 文本块 | **tool_calls / 结构化参数** 或直接文本 |
| ④ | 后端执行业务 | **自有 SaaS HTTP** | 工具参数 / JSON | 业务 JSON（差价、商品 ID 列表等） |
| ⑤ | 汇总成用户可见话术 | **Chat** | 问题 + 可选检索块 + **④ 的返回** | **统一回复** |

**次数粗算**：Embeddings（0～1，取决于是否做 RAG）+ Chat（常见 **2** 次：一次出工具、一次总结；无工具则可能 **1** 次）。

---

## 4. 与本仓库配置的对应关系

| 配置 | 作用 |
|------|------|
| `mall.llm.provider=kimi` | 对话走 Kimi（Moonshot OpenAI 兼容 Chat） |
| `mall.llm.embedding-enabled=false` | **不注册** `EmbeddingModel`，关闭自动 RAG；`KnowledgeService` 内语义检索短路为提示文案 |
| `mall.llm.embedding-enabled=true` | 注册 `OpenAiEmbeddingModel`，需可用的 Embeddings 权限；可与 `embedding-provider` 组合拆厂商 |

---

## 5. 文档索引

| 文档 | 内容侧重 |
|------|----------|
| `02_Architecture_Design.md` | 部署、Milvus 增量、混合检索与 Tool 业务规范 |
| `07_API_Integration_Spec.md` | 鉴权 Header、`/api/chat` 请求与响应示例 |
| 本文 `08_*.md` | 文本块形态、Embeddings vs Chat、端到端时序与 Mermaid 总览 |
