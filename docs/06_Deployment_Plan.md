# 06 部署方案 (Mall-Agent 面向阿里云)

本节专为线上阿里云环境 (Aliyun Cloud) 的底层发布与容器托管量身定制，核心目标在于与现有商城中台云资源的顶级内网高速打通，实现高吞吐流转。

## 1. 镜像构建与阿里云容器镜像服务 (ACR) 存储
所有环境丢弃实体服务器，在 CI/CD 流水线（如阿里云云效流水线 Flow、Gitlab CI 等）中基于 Docker 编排不保存状态的无状态镜像 (Stateless Image)：
```dockerfile
# 采用 Alpine 极简底座，最大程度缩减体积
FROM eclipse-temurin:17-jre-alpine
VOLUME /tmp
COPY target/mall-agent.jar app.jar
ENV TZ=Asia/Shanghai
# 闭源本地 Log 落盘，强行用控制台流配合阿里云 SLS (日志服务) 收割管理
ENTRYPOINT ["java", "-XX:+UseZGC", "-Djava.security.egd=file:/dev/./urandom", "-jar", "/app.jar"]
```
*   **镜像生命流向**: 打包后的产物统一推送 (Push) 至 **阿里云 ACR (Container Registry) 企业版实例库**。这能让您的正式环境在发版拉取镜像时享受恐怖的 VPC 级别内网千兆传输，瞬间启动！

## 2. 阿里云 Kubernetes 容器服务 (ACK) 云原内部署
将 `mall-agent` 托管部署在商城的原有的 **ACK 集群 (阿里云容器服务 Kubernetes 版)** 中，走内网环境深度融合。
*   **无敌的弹性资源配比**: Agent 自身是一个外呼 API 发送器核心而不参与底层计算（由 MiniMax 帮算，由 Milvus 帮查）。
    ```yaml
    resources:
      requests:
        cpu: "500m"
        memory: "1Gi"
      limits: # 高并发下防内存飙升被 K8s 恶意 kill 击毙
        cpu: "2000m"
        memory: "2Gi"   
    ```
*   **阿里云级别弹性伸缩器 (HPA)**: 在大型特惠店庆等促销激增节点，依靠拉高并监听阿里云上的在线 API QPS 请求频度以及 HTTP 响应时长。通过设定规则，当单节点 CPU > 70% 瞬间原地克隆多套新 Pod 以分流海量对话！

## 3. 云上核心重负荷中台组件选型与组装
*   **数据库底层**: 历史持久化冷存接管给 **阿里云 PolarDB for MySQL** 集群版；而动态定长的滑动窗口及上下文列队数据则放生到阿里云原生的 **ApsaraDB for Redis (阿里云微内核版)**。
*   **增量 MQ 消息队列**: 如果商城已有消息中间件，直接复用。若无，接入阿里云 **消息队列 AMQP 版 (基于 RabbitMQ)** 实现与商城商品上架系统之间的内网光速级消息投递。
*   **向量化检索引擎**: 由于我们在阿里系，推荐在自身闲置庞大的 **ACK 集群底层机器自行搭建部署一套开源版自建 Milvus (用 Helm 一键管理)**。既省下了在外部再购云服务器的庞大开销，甚至能直接用 K8s 集群的底层 Service 名称做局域解析互访！

## 4. 网络屏蔽壁垒与安全密钥管理 (Secret)
*   **绝对不可见的网格**: `Service` 类型严格配为 `ClusterIP`，切不可配为明文 `NodePort` 外泄。然后用阿里的网关 ALB Ingress 设置一个精准的路由路径（例如 `path=/api/agent`）向外吐出对话窗口即可，封口极其严密。
*   **云密级 Config 隔离锁**: 类似 `MiniMax API Key` 等能随意扣除资金额度的顶级配置账号，不能写进开发项目或者 Nacos 内任凭后端人员查阅。必须全部转化为企业版的 **K8s Sealed Secrets** 或利用阿里云 **KMS 秘钥管理服务** 做底层强加密映射。只允许发布时通过系统级的环境变量挂进服务器内部，切断一切代码层明文泄露风险。
