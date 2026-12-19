package com.dwl.service.agent.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Agent 记忆召回配置
 * <p>
 * 只控制记忆的向量化与语义召回；记忆落库、去重与置信度始终由 Java 写侧决定
 *
 * @Author ByDWL
 */
@Data
@ConfigurationProperties(prefix = "ai.memory")
public class AgentMemoryProperties {

    /**
     * 是否启用记忆召回；关闭时召回端口直接返回空，不调用 AI 服务
     */
    private boolean enabled = true;

    /**
     * 默认返回条数
     */
    private int topK = 3;

    /**
     * 默认相似度阈值
     */
    private double threshold = 0.60;

    /**
     * 单次召回候选记忆上限
     */
    private int maxCandidates = 500;

    /**
     * 期望向量模型，为空表示不限模型
     */
    private String embeddingModel = "";
}
