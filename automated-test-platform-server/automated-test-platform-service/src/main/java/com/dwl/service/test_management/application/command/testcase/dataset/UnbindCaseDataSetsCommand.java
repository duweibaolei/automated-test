package com.dwl.service.test_management.application.command.testcase.dataset;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 解绑用例测试数据集命令
 * <p>
 * dataSetId 为空表示清空该用例的全部数据集绑定
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        解绑用例测试数据集命令
        
        dataSetId 为空表示清空该用例的全部数据集绑定
        """)
public class UnbindCaseDataSetsCommand implements Serializable {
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
     * 数据集 ID (为空表示清空全部)
     */
    @Schema(description = "数据集 ID (为空表示清空全部)",
            example = "1")
    private Long dataSetId;
}
