package com.dwl.service.test_management.application.command.testcase.dataset;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 绑定用例测试数据集命令
 * <p>
 * 追加多选语义：同一用例可挂多个数据集，重复绑定幂等；
 * 覆盖式替换请先解绑或清空再绑定
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        绑定用例测试数据集命令
        
        追加多选语义：同一用例可挂多个数据集，重复绑定幂等；
        覆盖式替换请先解绑或清空再绑定
        """)
public class BindCaseDataSetsCommand implements Serializable {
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
     * 待绑定的数据集 ID 列表
     */
    @NotEmpty(message = "数据集 ID 列表不能为空")
    @Schema(description = "待绑定的数据集 ID 列表",
            example = "[1, 2]",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> dataSetIds;
}
