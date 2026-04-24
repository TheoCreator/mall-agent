package com.mall.agent.tool;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class PromotionTools {

    @Tool("当用户询问商城的各种满减、满赠活动的差价或规则凑单时，调用此工具向底层系统索要活动商品池和差价。")
    public Map<String, Object> calculatePromotionDifference(
            @P("用户的唯一业务ID或身份标示") String userId) {

        log.info("Agent Tool Execution -> [calculatePromotionDifference] for User: {}", userId);

        // 架构计划中的 Mock 逻辑，实际需走 HTTP 请求商城后端 /mock-api/promotion/calculate
        // 此返回值将被 LLM 自动截获，停止生成并根据这些数据结合意图进行回复构建。

        List<String> availableProductIds = Arrays.asList("P1001", "P1005", "P1029");
        return Map.of(
                "promotionName", "满5000送维C大砍价",
                "gapAmount", 214.50,
                "availableProductIds", availableProductIds
        );
    }
}
