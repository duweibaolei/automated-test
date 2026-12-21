package com.dwl.service.knowledge.config;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 知识库配置
 * <p>
 * 检索默认参数与开关；写库始终由 Java 承担，此处只控制检索行为
 *
 * @Author ByDWL
 */
@Data
@ConfigurationProperties(prefix = "ai.knowledge")
@Schema(description = """
        知识库配置
        
        检索默认参数与开关；写库始终由 Java 承担，此处只控制检索行为
        """)
public class KnowledgeProperties {

    /**
     * 是否启用知识检索
     */
    @Schema(description = "是否启用知识检索")
    private boolean enabled = true;

    /**
     * 默认返回条数
     */
    @Schema(description = "默认返回条数", example = "5")
    private int topK = 5;

    /**
     * 默认相似度阈值
     */
    @Schema(description = "默认相似度阈值", example = "0.0")
    private double threshold = 0.0;

    /**
     * 单次候选切片上限
     */
    @Schema(description = "单次候选切片上限", example = "5000")
    private int maxCandidates = 5000;

    /**
     * 期望向量模型，为空表示不校验
     */
    @Schema(description = "期望向量模型，为空表示不校验")
    private String embeddingModel = "";
}
