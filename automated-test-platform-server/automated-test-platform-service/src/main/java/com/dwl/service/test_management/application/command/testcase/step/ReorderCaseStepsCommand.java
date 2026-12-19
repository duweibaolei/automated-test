package com.dwl.service.test_management.application.command.testcase.step;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 用例步骤排序命令
 * <p>
 * stepIds 必须包含该用例当前的全部步骤，且不允许重复；列表下标决定新的步骤顺序
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        用例步骤排序命令
        
        stepIds 必须包含该用例当前的全部步骤，且不允许重复；列表下标决定新的步骤顺序
        """)
public class ReorderCaseStepsCommand implements Serializable {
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
     * 按目标顺序排列的步骤 ID 列表
     */
    @NotEmpty(message = "步骤 ID 列表不能为空")
    @Schema(description = "按目标顺序排列的步骤 ID 列表",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> stepIds;
}
