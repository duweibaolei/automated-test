package com.dwl.service.quality.application.command;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI 根因分析命令
 * <p>
 * 对报告中的一条失败执行记录触发 AI 根因分析并落库
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        AI 根因分析命令
        
        对报告中的一条失败执行记录触发 AI 根因分析并落库
        """)
public class AnalyzeRootCauseCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 报告 ID
     */
    @Schema(description = "报告 ID")
    private Long reportId;

    /**
     * 执行记录 ID
     */
    @Schema(description = "执行记录 ID")
    private Long executionId;
}
