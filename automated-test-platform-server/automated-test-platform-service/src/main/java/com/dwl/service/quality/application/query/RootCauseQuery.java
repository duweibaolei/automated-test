package com.dwl.service.quality.application.query;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI 根因分析查询
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = "AI 根因分析查询")
public class RootCauseQuery implements Serializable {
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
