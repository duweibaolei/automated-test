package com.dwl.model.domain.agent.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.AggregateRoot;
import com.dwl.common.enums.agent.AgentMemorySourceType;
import com.dwl.common.enums.agent.MemoryType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Agent 长期记忆聚合根
 * <p>
 * 智能体域的聚合根，存储 Agent 的历史分析模式与反馈学习数据
 * <p>
 * 包含：记忆类型、来源类型、模式键值、置信度、命中次数
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("agent_memory")
@Schema(description = """
        Agent 长期记忆聚合根
        
        智能体域的聚合根，存储 Agent 的历史分析模式与反馈学习数据
        
        包含：记忆类型、来源类型、模式键值、置信度、命中次数
        """)
public class AgentMemory extends AggregateRoot<Long> {

    /**
     * 初始置信度：中性先验，不假设单次结论可直接采纳
     */
    public static final BigDecimal INITIAL_CONFIDENCE = new BigDecimal("0.50");
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 每次同键复现的置信度增量
     */
    private static final BigDecimal CONFIDENCE_STEP = new BigDecimal("0.10");

    /**
     * 置信度上限：保留结论被后续推翻的余地
     */
    private static final BigDecimal MAX_CONFIDENCE = new BigDecimal("0.95");

    /**
     * 记忆类型
     */
    @Schema(description = "记忆类型",
            example = "pattern",
            implementation = MemoryType.class)
    private String memoryType;

    /**
     * 来源类型
     */
    @Schema(description = "来源类型",
            example = "risk_analysis",
            implementation = AgentMemorySourceType.class)
    private String sourceType;

    /**
     * 来源业务 ID
     */
    @Schema(description = "来源业务 ID")
    private Long sourceId;

    /**
     * 模式键
     */
    @Schema(description = "模式键",
            example = "src/main/java/com/dwl/service")
    private String patternKey;

    /**
     * 模式值
     */
    @Schema(description = "模式值")
    private String patternValue;

    /**
     * 置信度
     */
    @Schema(description = "置信度",
            example = "0.85")
    private BigDecimal confidence;

    /**
     * 命中次数
     */
    @Schema(description = "命中次数",
            example = "5")
    private Integer hitCount;

    /**
     * 记忆文本 SHA-256
     */
    @Schema(description = "记忆文本 SHA-256 (十六进制)")
    private String contentChecksum;

    /**
     * 向量模型名称
     */
    @Schema(description = "向量模型名称",
            example = "qwen3-embedding:0.6b")
    private String embeddingModel;

    /**
     * 向量维度
     */
    @Schema(description = "向量维度",
            example = "1024")
    private Integer dim;

    /**
     * 向量原始字节（小端 float32）
     */
    @Schema(description = "向量：小端 float32 原始字节，长度 = dim * 4")
    private byte[] embedding;


    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建 Agent 长期记忆
     *
     * @param memoryType   记忆类型
     * @param sourceType   来源类型
     * @param sourceId     来源业务 ID
     * @param patternKey   模式键
     * @param patternValue 模式值
     * @param confidence   置信度
     * @return 新 Agent 长期记忆
     */
    public static AgentMemory create(String memoryType, String sourceType, Long sourceId, String patternKey,
                                     String patternValue, BigDecimal confidence) {
        return AgentMemory.builder()
                .memoryType(memoryType).sourceType(sourceType).sourceId(sourceId)
                .patternKey(patternKey).patternValue(patternValue)
                .confidence(Objects.isNull(confidence) ? INITIAL_CONFIDENCE : confidence).hitCount(1).build();
    }

    /**
     * 创建模式记忆
     *
     * @param sourceType   来源类型
     * @param sourceId     来源业务 ID
     * @param patternKey   模式键
     * @param patternValue 模式值
     * @param confidence   置信度
     * @return 模式记忆
     */
    public static AgentMemory createPattern(String sourceType, Long sourceId, String patternKey,
                                            String patternValue, BigDecimal confidence) {
        return create(MemoryType.PATTERN.getCode(), sourceType, sourceId, patternKey, patternValue, confidence);
    }

    /**
     * 创建偏好记忆
     *
     * @param sourceType   来源类型
     * @param sourceId     来源业务 ID
     * @param patternKey   模式键
     * @param patternValue 模式值
     * @param confidence   置信度
     * @return 偏好记忆
     */
    public static AgentMemory createPreference(String sourceType, Long sourceId, String patternKey,
                                               String patternValue, BigDecimal confidence) {
        return create(MemoryType.PREFERENCE.getCode(), sourceType, sourceId, patternKey, patternValue, confidence);
    }

    /**
     * 创建反馈记忆
     *
     * @param sourceType   来源类型
     * @param sourceId     来源业务 ID
     * @param patternKey   模式键
     * @param patternValue 模式值
     * @param confidence   置信度
     * @return 反馈记忆
     */
    public static AgentMemory createFeedback(String sourceType, Long sourceId, String patternKey,
                                             String patternValue, BigDecimal confidence) {
        return create(MemoryType.FEEDBACK.getCode(), sourceType, sourceId, patternKey, patternValue, confidence);
    }

    /**
     * 命中计数并累加置信度
     * <p>
     * 同一 (sourceType，patternKey) 每被再次观测一次，置信度从 0.50 起每次加 0.10，上限 0.95
     */
    public void hit() {
        this.hitCount = (Objects.isNull(this.hitCount) ? 0 : this.hitCount) + 1;
        this.confidence = nextConfidence();
    }

    /**
     * 计算下一次置信度
     *
     * @return 保留两位小数的置信度
     */
    private BigDecimal nextConfidence() {
        int repeats = Math.max(0, this.hitCount - 1);
        return INITIAL_CONFIDENCE.add(CONFIDENCE_STEP.multiply(BigDecimal.valueOf(repeats)))
                .min(MAX_CONFIDENCE)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 写入向量化结果
     *
     * @param embeddingModel  向量模型名称
     * @param dim             向量维度
     * @param embedding       向量原始字节（小端 float32）
     * @param contentChecksum 记忆文本 SHA-256
     */
    public void applyEmbedding(String embeddingModel, Integer dim, byte[] embedding, String contentChecksum) {
        this.embeddingModel = embeddingModel;
        this.dim = dim;
        this.embedding = embedding;
        this.contentChecksum = contentChecksum;
    }

    /**
     * 是否已有可用于召回的向量
     *
     * @return true 表示可参与语义召回
     */
    public boolean hasEmbedding() {
        return Objects.nonNull(embedding) && embedding.length > 0 && Objects.nonNull(dim) && dim > 0
                && Objects.nonNull(embeddingModel) && !embeddingModel.isBlank();
    }

    /**
     * 构建向量化文本
     * <p>
     * 模式键提供语义锚点，模式值提供结论正文
     *
     * @return 向量化文本
     */
    public String memoryText() {
        String key = Objects.isNull(patternKey) ? "" : patternKey.trim();
        String value = Objects.isNull(patternValue) ? "" : patternValue.trim();
        return key.isEmpty() ? value : key + "\n" + value;
    }

    /**
     * 更新置信度
     *
     * @param confidence 置信度
     */
    public void updateConfidence(BigDecimal confidence) {
        this.confidence = confidence;
    }

    /**
     * 判断是否为模式记忆
     *
     * @return 为模式记忆时返回 true
     */
    public boolean isPattern() {
        return MemoryType.PATTERN.getCode().equals(this.memoryType);
    }

    /**
     * 判断是否为偏好记忆
     *
     * @return 为偏好记忆时返回 true
     */
    public boolean isPreference() {
        return MemoryType.PREFERENCE.getCode().equals(this.memoryType);
    }

    /**
     * 判断是否为反馈记忆
     *
     * @return 为反馈记忆时返回 true
     */
    public boolean isFeedback() {
        return MemoryType.FEEDBACK.getCode().equals(this.memoryType);
    }

}
