# 07 API 联调规范与请求参考 (Mall-Agent)

本指南专供商城前端团队（H5/小程序/Web）及后端网关架构团队查阅，用于清晰指导如何低成本标准接入并联调 `mall-agent` 大模型微服务后端。

## 1. 接口鉴权体系基准 (Auth)
所有流向 `mall-agent` 的 HTTP 外部请求均会被全局的 `AuthInterceptor` 所拦截。调用方（如商城网关）必须在 Header（头部）强制装载以下参数：
*   **`x-mall-app-key`**: 分配给内部系统的通讯秘钥（目前本地或 SIT 环境可使用默认的: `mall-agent-debug-key` 放行）
*   **`x-timestamp-sign`**: 防止被抓包装重放的签名值（V1研发期间暂不验证强密码学签名，随意传入长整型时间戳占位例如 `1710123123` 即可）

## 2. 核心主干问答接口调用指南 (Chat Endpoint)

**接口资源**:  `POST /api/chat`
**业务定义**: 承接用户的文本闲聊/提问，在引擎中经历 RAG 知识检索、Tool 调用组装等流转后，向前端抛出最终答复。

### 2.1 Postman / cURL 请求结构实例
请将此 JSON 放入 Payload 进行连通性尝试：
```json
// Headers:
// Content-Type: application/json
// x-mall-app-key: mall-agent-debug-key
// x-timestamp-sign: 1712312312

// Request Body:
{
  "userId": "10086",
  "tenantId": "VIP_GROUP_A",
  "message": "我要买蛋白粉送人，帮我看看有没有什么适合中老年的低价补品可以凑够5000送维C的活动？"
}
```

### 2.2 响应体回文判定 (Response Payload)
微服务默认对外采用统一的 `ApiResponse<T>` 标准壳抛出：
```json
{
  "code": 200,
  "msg": "Success",
  "data": "亲，我已为您查询到您距离 5000 送 维C 促销还差额 214 元。为您在您的可售商品池内匹配到 [汤臣倍健液体钙]与[护眼颗粒]两款商品，加入购物车刚好可参与满赠，要我帮您加进去吗？"
}
```

## 3. 前端界面调试预演机制 (Local Mock)
为了避免阻塞前后台同事的发版日程，在原商城 `满减促销核心系统` 未抛出最终外部接口给 Agent 打通前：
*   我们编写的 Tool 函数 (`calculatePromotionDifference`) 里已埋入了强隔离的假差价代码返回值 `214.50`。
*   这保障了只要您从本地或网页对 `localhost:8080/api/chat` 发送那句请求报文，系统就可以行云流水地打通“意图收集 -> 工具中断 -> 二次组装生成”的大模型逻辑链。
*   建议前端利用这个极佳的真机接口，打磨对话气泡框渲染逻辑以及“流式等待 1-2 秒长连接”时的 Loading 转圈动画。
