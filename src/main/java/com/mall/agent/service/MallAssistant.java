package com.mall.agent.service;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import dev.langchain4j.service.spring.AiService;

/**
 * 核心的 Agent 抽象接口。
 * 会由 langchain4j-spring-boot-starter 动态生成代理实现。
 */
@AiService
public interface MallAssistant {

    // 后期我们将其移至 MySQL 中动态拉取，第一版先写死在此验证主链路
    @SystemMessage({
        "你是汤臣倍健 B2B 商城的首席智能采购助手。",
        "你必须严格遵循以下原则：",
        "1. 永远保持专业、礼貌的客服语气。",
        "2. 如果用户闲聊（如问天气、写代码），请婉拒并把话题引回商城的商品或促销服务。",
        "3. 在回答商品价格和凑单金额前，务必调用预设的 Tool 工具查询核实，禁止凭空捏造价格！",
        "4. 当前交谈的用户的租户 ID 为 {{tenantId}}，此为其严格的数据隔离边界。"
    })
    String chat(
            @MemoryId String sessionId,   // 拦截此参数用作滑动窗口隔离 Key
            @UserMessage String userMessage,
            @V("tenantId") String tenantId // 供 Prompt 增强渲染的变量
    );
}
