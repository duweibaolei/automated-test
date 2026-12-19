package com.dwl.service.quality.application.port.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 根因分析请求
 *
 * @param caseName     用例名称
 * @param errorMessage 错误信息
 * @param executionLog 步骤执行日志
 * @param taskId       关联任务 ID
 * @Author ByDWL
 */
@Schema(description = "根因分析请求")
public record RootCauseAnalysisRequest(
        String caseName,
        String errorMessage,
        String executionLog,
        Long taskId
) {
}
