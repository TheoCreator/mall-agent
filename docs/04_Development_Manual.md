# 04 开发手册 (Mall-Agent)

## 1. 核心依赖集成 (Maven)
由于使用的是 Spring Boot 3 标准应用工程，请在 `pom.xml` 中引入：
```xml
<!-- Spring Boot 集成启动器与 LangChain4j 桥接 -->
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-spring-boot-starter</artifactId>
    <version>0.35.0</version> 
</dependency>
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-open-ai</artifactId> 
</dependency>
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-milvus</artifactId>
</dependency>
```

## 2. 本地全栈开发环境搭建 (Docker Compose)
为了让研发在本地能快速把项目跑起来，无需依赖不稳定的远程测试服进行造数据，我们通过 `docker-compose.yml` 一键拉起所有所需的数据组件：
```yaml
version: '3.8'
services:
  mysql:
    image: mysql:8.0
    ports: ["3306:3306"]
    environment:
      MYSQL_ROOT_PASSWORD: root
      MYSQL_DATABASE: mall_agent_local
  redis:       # 提供冷热分离会话上下文窗口
    image: redis:7.0-alpine
    ports: ["6379:6379"]
  rabbitmq:    # 提供商品改版消息实时通道
    image: rabbitmq:3-management
    ports: ["5672:5672", "15672:15672"]
  milvus-standalone: # 提供向量库环境
    image: milvusdb/milvus:v2.4.x-lite
    ports: ["19530:19530", "9091:9091"]
```
启动命令：`docker-compose up -d` 即可获得一个极度纯净且互不干扰的本地应用数据库矩阵。

## 3. Mall API 底层接口 Mock 方案 (WireMock)
**痛点**：在原 B2B 商城系统还没对接好 HTTP 联调环境前，绝对不能阻塞 Agent 项目的快速开发迭代。
**解法**：在开发环境中引入 `WireMock` 框架（或使用 Spring `MockBean`）。在 `src/test/java` 目录下启动一个独立的 HTTP Server 霸占一个小端口，模拟对端商城：
- **模拟满建询价：** 监听 `POST /mock-api/promotion/calculate`，写死返回 JSON `{"code":200, "data": {"gapAmount": 20.0, "availableProductIds": ["P1","P2"]}}`。
- **模拟加下单车：** 监听 `POST /mock-api/cart/add`，写死返回 `{"code":200, "msg": "加购成功"}`。

我们在本地开发时的 `application.yml` 里直接把商城网关的 `baseUrl` 指向 `localhost:8080/mock-api`，就能让本地跑着的大模型**闭环完成全套 “自然语言询问 -> 触发外部工具调用 -> 拿到 Mock 参数作分析并推荐” 的神级研发调试**！

## 4. 离线文档与 RAG 知识库预处理
产品团队提供的商城规范 `PDF` 与 `Markdown` FQA，放入项目的 `src/main/resources/knowledge_base/`。利用 `Apache PDFBox` 读取大段内容，通过 `RecursiveCharacterTextSplitter` 搭配 MiniMax 的 Embedding 接口，即刻刷入本地的 Milvus 中完成 RAG 铺垫。
