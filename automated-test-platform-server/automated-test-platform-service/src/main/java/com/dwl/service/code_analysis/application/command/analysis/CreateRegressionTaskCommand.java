package com.dwl.service.code_analysis.application.command.analysis;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 生成变更分析回归任务命令
 * <p>
 * 按变更分析已圈选的用例创建回归任务；只创建待执行任务，不触发执行
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        生成变更分析回归任务命令
        
        按变更分析已圈选的用例创建回归任务；只创建待执行任务，不触发执行
        """)
public class CreateRegressionTaskCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 变更分析 ID，以路径参数为准
     */
    @Schema(description = "变更分析 ID，以路径参数为准")
    private Long analysisId;

    /**
     * 任务名称；为空时使用默认名称
     */
    @Size(max = 256, message = "任务名称长度不能超过 256")
    @Schema(description = "任务名称；为空时使用默认名称",
            example = "登录模块回归测试")
    private String taskName;

    /**
     * 纳入任务的用例 ID；为空时使用该分析已圈选的用例
     */
    @Schema(description = "纳入任务的用例 ID；为空时使用该分析已圈选的用例")
    private List<Long> caseIds;
}
