package com.dwl.model.domain.code_analysis.event;

import com.dwl.common.ddd.DomainEvent;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.ToString;

import java.io.Serial;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 变更分析完成事件
 * <p>
 * 当 ChangeAnalysis 聚合根进入 completed 状态时发布
 * 下游可用于：触发风险评级、变更圈选、用例推荐与看板刷新
 *
 * @Author ByDWL
 */
@Getter
@ToString(callSuper = true)
@Schema(description = """
        变更分析完成事件
        
        当 ChangeAnalysis 聚合根进入 completed 状态时发布
        下游可用于：触发风险评级、变更圈选、用例推荐与看板刷新
        """)
public class ChangeAnalysisCompletedEvent extends DomainEvent {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 分析 ID
     */
    @Schema(description = "分析 ID")
    private final Long analysisId;

    /**
     * 分析编号
     */
    @Schema(description = "分析编号")
    private final String analysisNo;

    /**
     * 仓库 ID
     */
    @Schema(description = "仓库 ID")
    private final Long repoId;

    /**
     * 分支名
     */
    @Schema(description = "分支名")
    private final String branch;

    /**
     * 起始 Commit Hash
     */
    @Schema(description = "起始 Commit Hash")
    private final String startCommitHash;

    /**
     * 截止 Commit Hash
     */
    @Schema(description = "截止 Commit Hash")
    private final String endCommitHash;

    /**
     * 触发来源
     */
    @Schema(description = "触发来源")
    private final String triggerSource;

    /**
     * 手动触发用户 ID
     */
    @Schema(description = "手动触发用户 ID")
    private final Long triggerUserId;

    /**
     * AI 风险等级
     */
    @Schema(description = "AI 风险等级")
    private final String riskLevel;

    /**
     * AI 变更摘要
     */
    @Schema(description = "AI 变更摘要")
    private final String aiSummary;

    /**
     * AI 测试建议
     */
    @Schema(description = "AI 测试建议")
    private final String aiTestSuggestion;

    /**
     * 分析完成时间
     */
    @Schema(description = "分析完成时间")
    private final LocalDateTime completedAt;

    /**
     * 构造函数
     *
     * @param changeAnalysis 变更分析聚合根
     */
    public ChangeAnalysisCompletedEvent(ChangeAnalysis changeAnalysis) {
        super();
        this.analysisId = changeAnalysis.getId();
        this.analysisNo = changeAnalysis.getAnalysisNo();
        this.repoId = changeAnalysis.getRepoId();
        this.branch = changeAnalysis.getBranch();
        this.startCommitHash = changeAnalysis.getStartCommitHash();
        this.endCommitHash = changeAnalysis.getEndCommitHash();
        this.triggerSource = changeAnalysis.getTriggerSource();
        this.triggerUserId = changeAnalysis.getTriggerUserId();
        this.riskLevel = changeAnalysis.getRiskLevel();
        this.aiSummary = changeAnalysis.getAiSummary();
        this.aiTestSuggestion = changeAnalysis.getAiTestSuggestion();
        this.completedAt = LocalDateTime.now();
    }

    /**
     * 反序列化构造函数
     * <p>
     * MQ 消费者按 JSON 还原事件实例，字段与序列化输出一一对应
     *
     * @param eventId          事件唯一标识
     * @param occurredAt       事件发生时间
     * @param eventType        事件类型
     * @param analysisId       分析 ID
     * @param analysisNo       分析编号
     * @param repoId           仓库 ID
     * @param branch           分支名
     * @param startCommitHash  起始提交哈希
     * @param endCommitHash    截止提交哈希
     * @param triggerSource    触发来源
     * @param triggerUserId    手动触发用户 ID
     * @param riskLevel        风险等级
     * @param aiSummary        AI 变更摘要
     * @param aiTestSuggestion AI 测试建议
     * @param completedAt      分析完成时间
     */
    @JsonCreator
    public ChangeAnalysisCompletedEvent(
            @JsonProperty("eventId") String eventId,
            @JsonProperty("occurredAt") LocalDateTime occurredAt,
            @JsonProperty("eventType") String eventType,
            @JsonProperty("analysisId") Long analysisId,
            @JsonProperty("analysisNo") String analysisNo,
            @JsonProperty("repoId") Long repoId,
            @JsonProperty("branch") String branch,
            @JsonProperty("startCommitHash") String startCommitHash,
            @JsonProperty("endCommitHash") String endCommitHash,
            @JsonProperty("triggerSource") String triggerSource,
            @JsonProperty("triggerUserId") Long triggerUserId,
            @JsonProperty("riskLevel") String riskLevel,
            @JsonProperty("aiSummary") String aiSummary,
            @JsonProperty("aiTestSuggestion") String aiTestSuggestion,
            @JsonProperty("completedAt") LocalDateTime completedAt) {
        super(eventId, occurredAt, eventType);
        this.analysisId = analysisId;
        this.analysisNo = analysisNo;
        this.repoId = repoId;
        this.branch = branch;
        this.startCommitHash = startCommitHash;
        this.endCommitHash = endCommitHash;
        this.triggerSource = triggerSource;
        this.triggerUserId = triggerUserId;
        this.riskLevel = riskLevel;
        this.aiSummary = aiSummary;
        this.aiTestSuggestion = aiTestSuggestion;
        this.completedAt = completedAt;
    }

    /**
     * 聚合根标识
     *
     * @return 分析 ID 字符串
     */
    @Override
    public String aggregateId() {
        return Objects.isNull(analysisId) ? null : String.valueOf(analysisId);
    }

}