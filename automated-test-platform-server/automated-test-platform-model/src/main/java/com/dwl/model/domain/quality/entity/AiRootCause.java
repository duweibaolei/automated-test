package com.dwl.model.domain.quality.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * AI 根因分析实体
 * <p>
 * TestReport 聚合内的实体，记录 AI 对测试失败的根因分析结果
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("ai_root_cause")
@Schema(description = """
        AI 根因分析实体
        
        TestReport 聚合内的实体，记录 AI 对测试失败的根因分析结果
        """)
public class AiRootCause extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 执行记录 ID
     */
    @Schema(description = "执行记录 ID")
    private Long executionId;

    /**
     * 报告 ID
     */
    @Schema(description = "报告 ID")
    private Long reportId;

    /**
     * AI 分析可能原因
     */
    @Schema(description = "AI 分析可能原因")
    private String possibleCause;

    /**
     * 置信度
     */
    @Schema(description = "置信度",
            example = "85")
    private Integer confidence;

    /**
     * 修复建议
     */
    @Schema(description = "修复建议")
    private String fixSuggestion;

    /**
     * AI 模型版本
     */
    @Schema(description = "AI 模型版本",
            example = "glm-5.2")
    private String modelVersion;

    /**
     * 分析时间
     */
    @Schema(description = "分析时间")
    private LocalDateTime analyzedAt;

    /**
     * 工厂方法：创建 AI 根因分析
     *
     * @param executionId   执行记录 ID
     * @param reportId      报告 ID
     * @param possibleCause AI 分析可能原因
     * @param confidence    置信度
     * @param fixSuggestion 修复建议
     * @param modelVersion  AI 模型版本
     * @return 新 AI 根因分析
     */
    public static AiRootCause create(Long executionId, Long reportId, String possibleCause, Integer confidence,
                                     String fixSuggestion, String modelVersion) {
        return AiRootCause.builder()
                .executionId(executionId)
                .reportId(reportId)
                .possibleCause(possibleCause)
                .confidence(confidence)
                .fixSuggestion(fixSuggestion)
                .modelVersion(modelVersion)
                .analyzedAt(LocalDateTime.now())
                .build();
    }

}
