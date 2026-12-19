package com.dwl.service.test_management.application.command.testcase.step;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 删除用例步骤命令
 * <p>
 * 删除后剩余步骤按原相对顺序重新连续编号
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        删除用例步骤命令
        
        删除后剩余步骤按原相对顺序重新连续编号
        """)
public class DeleteCaseStepCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用例 ID
     */
    @Schema(description = "用例 ID",
            example = "1")
    @NotNull(message = "用例 ID 不能为空")
    private Long caseId;

    /**
     * 步骤 ID
     */
    @Schema(description = "步骤 ID",
            example = "1")
    @NotNull(message = "步骤 ID 不能为空")
    private Long stepId;
}
