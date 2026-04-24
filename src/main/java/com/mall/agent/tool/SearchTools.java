package com.mall.agent.tool;

import com.mall.agent.service.KnowledgeService;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class SearchTools {

    private final KnowledgeService knowledgeService;

    @Tool("当用户询问特定功效、名称、成分的商品时，调用此工具去商城底库精准找货。如果你之前通过满减接口拿到了可用的商品 ID 列表，务必作为第三个参数传进来以防选错货。")
    public String searchMallProducts(
            @P("用户的搜索自然语言语义，例如：中老年人补钙推荐什么？") String userQuery,
            @P("当前用户的租户组别，必须带上以防越权") String tenantId,
            @P("（可选参数）指定的合法商品ID范围列表。如果不为空，意味着这批货是被特定活动绑死的商品，系统只会在这些商品里找") List<String> allowedProductIds) {

        log.info("Agent Tool Execution -> [searchMallProducts] Semantic=[{}] | Constraints=[{}]", userQuery, allowedProductIds != null);
        
        // 挂载执行混合检索逻辑拉取商城在库 SKU 数据
        return knowledgeService.hybridSearchProducts(userQuery, tenantId, allowedProductIds);
    }
    
    @Tool("当用户询问任何关于公司发货、退款、满减规则限制、系统操作配置等条款知识时，调用此工具查帮助手册。")
    public String searchRegulations(
            @P("用户的疑问点或痛点摘要，用自然语言概括") String query,
            @P("用户的权限身份(从系统注入获取)，决定可以看那种制度") String role) {
            
        log.info("Agent Tool Execution -> [searchRegulations]");
        return knowledgeService.searchFqa(query, role);
    }
}
