package com.dwl.service.quality.application.port.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 根因分析结果
 *
 * @param possibleCause AI 分析可能原因
 * @param confidence    置信度 (0-1)
 * @param suggestions   修复建议列表
 * @Author ByDWL
 */
@Schema(description = "根因分析结果")
public record RootCauseAnalysisResult(
        String possibleCause,
        double confidence,
        List<String> suggestions
) {
}
