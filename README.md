# 🛒 Mall-Agent (B2B 商城智能架构微服务)

## 📌 项目概述 (Project Overview)
`mall-agent` 是基于大语言模型（LLM）与 RAG 检索增强生成技术打造的新一代 B2B 智能电商中台 Agent 独立微服务。
本服务通过剥离老旧的单体架构规则引擎，采用 LangChain4j 调度底层（兼容 OpenAI 协议的 MiniMax）智能体，深度挂载原商城的 HTTP 促销 `Function Calling` (Tool) 实现：**智能选品搜索、满赠满减动态核算凑单、复杂 FQA 销售政策与分权问答解答**。

## 🛠️ 核心技术栈 (Tech Stack)
- **核心框架**: Spring Boot 3.2.x 
- **大模型基座通信**: `LangChain4j` + MiniMax API
- **向量数据库 (Vector DB)**: Milvus (负责实现 `Hybrid Search` 与 RAG)
- **高并发状态流管控**: Redis 7.x (用于会话 `Sliding Window Memory` 滑动窗口上下文隔离)
- **异构异步通信**: RabbitMQ (负责拦截原商城 MySQL Binlog 商品库变动，解耦实现向量库数据的非阻塞 Upsert)
- **容器化基建**: Docker & Kubernetes (ACK) 生产级编排

---

## 🚀 本地开发与联调手册 (Quick Start)

为确保团队成员（或前端/客户端工程师）拉取代码后能够做到分钟级环境隔离与急速启动，我们统一采用 Docker Compose 提供基础设施沙盒。

### 1. 启动本地沙盒基建环境 (Infrastructure Bootstrapping)
确保宿主机已安装 Docker Desktop。在项目根目录下执行：
```bash
docker-compose up -d
```
> **观测节点**: 该命令将后台同时拉起 MySQL (3306)、Redis (6379)、RabbitMQ (5672) 及 Milvus (19530) 等微服务四件套，并构建专用跨主机通信网桥 (Bridge Network)。

### 2. 初始化核心凭证与模型鉴权 (LLM Auth Configuration)
出于大厂白名单与防泄露红线，大模型生产级 API Key 不得硬编码于代码仓库。在本地开发组阶段，请配置您的专属 MiniMax 秘钥：
- **方式 A (规范推荐)**: 在 IDEA 或启动指令中追加 JVM 参数 `-DMINIMAX_API_KEY=您个人申请的真实秘钥`
- **方式 B (急速测试)**: 临时修改 `src/main/resources/application.yml` 文件中 `api-key:` 后方的占位符。

### 3. IDE 进程装载与点火
在 IntelliJ IDEA 或 Eclipse 主流 IDE 中，找到入口主类 `com.mall.agent.MallAgentApplication` 并执行 `main` 方法，以拉起 Embedded Tomcat 容器。
> 控制台输出标语: `✅ Mall Agent AI Subsystem Started Successfully!` 代表成功点火。

### 4. POST 端点接口预检 (Endpoint Verification)
网关注册的拦截器已强制启用鉴权机制 (`AuthInterceptor`)。前端研发在 Postman 或 cURL 中必须依照如下标准报文测试底层心跳与 RAG 动作大声：

**HTTP 请求规范范例**:
```http
POST /api/chat HTTP/1.1
Host: localhost:8080
Content-Type: application/json
x-mall-app-key: mall-agent-debug-key
x-timestamp-sign: 1712000000

{
  "userId": "Developer-Local-01",
  "tenantId": "VIP_GROUP_A",
  "message": "我要买蛋白粉送人，帮我看看有没有什么适合中老年的低价补品可以凑够5000送维C的活动？"
}
```

**cURL 测试命令（Windows CMD）**（服务默认 `http://localhost:8080`，与上文请求体、鉴权头一致）:

在 **命令提示符** 中请使用 **`curl.exe`**。多行续行只能在行尾写 **`^`**（**`^` 后不能有空格**）；不要使用 PowerShell 的反引号 `` ` ``，否则每行会被拆成独立命令并容易得到 `401` 或「`-H` 不是内部或外部命令」。

**多行（CMD）**:

```bat
curl.exe -s -X POST "http://localhost:8080/api/chat" ^
  -H "Content-Type: application/json" ^
  -H "x-mall-app-key: mall-agent-debug-key" ^
  -H "x-timestamp-sign: 1712000000" ^
  -d "{\"userId\":\"Developer-Local-01\",\"tenantId\":\"VIP_GROUP_A\",\"message\":\"我要买蛋白粉送人，帮我看看有没有什么适合中老年的低价补品可以凑够5000送维C的活动？\"}"
```

**一行（CMD）**（`-d` 内 JSON 的双引号写成 `\"`）:

```bat
curl.exe -s -X POST "http://localhost:8080/api/chat" -H "Content-Type: application/json" -H "x-mall-app-key: mall-agent-debug-key" -H "x-timestamp-sign: 1712000000" -d "{\"userId\":\"Developer-Local-01\",\"tenantId\":\"VIP_GROUP_A\",\"message\":\"我要买蛋白粉送人，帮我看看有没有什么适合中老年的低价补品可以凑够5000送维C的活动？\"}"
```

若使用 **PowerShell**，请改用反引号续行，且 `-d` 可用单引号包住 JSON；勿把本节 CMD 示例直接粘贴进 PowerShell（引号规则不同）。

---

## 📚 延伸阅读与开发规范 (Documentation Navigation)
如果您是二次接手的 AI 后端开发者或 DevOps 工程师，请一定要前往 `docs/` 目录检索我们最初制定的顶层规划文档群：
1. `02_Architecture_Design.md` - 深度剖析**多租户数据墙结构**与 Milvus **混合标量检索 (Hybrid Search)** 实现细节。
2. `03_Code_Specifications.md` - Agent **热冷分离记忆架构设计**与动态 Prompt 在 MySQL 的规约。
3. `07_API_Integration_Spec.md` - 专供前端 UI/交互开发的会话气泡窗打桩与极速测试指南。
4. `08_RAG_Embedding_and_LLM_Pipeline.md` - **RAG / Embedding / Chat / Tool** 时序、文本块示例与 Mermaid 总览。
