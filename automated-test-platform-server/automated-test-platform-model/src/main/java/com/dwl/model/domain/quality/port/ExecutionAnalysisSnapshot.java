package com.dwl.model.domain.quality.port;


import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;

/**
 * 执行记录分析上下文快照
 * <p>
 * 质量报表域调用 AI 根因分析所需的失败上下文，由 ACL 跨域读取执行记录、用例与步骤结果后组装
 *
 * @param executionId  执行记录 ID
 * @param taskId       关联任务 ID
 * @param caseName     用例名称
 * @param errorMessage 错误信息
 * @param executionLog 步骤执行日志
 * @Author ByDWL
 */
@Schema(description = """
        执行记录分析上下文快照
        
        质量报表域调用 AI 根因分析所需的失败上下文，由 ACL 跨域读取执行记录、用例与步骤结果后组装
        """)
public record ExecutionAnalysisSnapshot(
        @Schema(description = "执行记录 ID") Long executionId,
        @Schema(description = "关联任务 ID") Long taskId,
        @Schema(description = "用例名称") String caseName,
        @Schema(description = "错误信息") String errorMessage,
        @Schema(description = "步骤执行日志") String executionLog
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
