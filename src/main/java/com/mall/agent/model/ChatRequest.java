package com.mall.agent.model;

import lombok.Data;

@Data
public class ChatRequest {
    private String userId;     // 提问用户的唯一ID (必须)
    private String tenantId;   // 用户所属的租户组别 (用于 Milvus 数据物理隔离)
    private String message;    // 用户的提问文字
}
