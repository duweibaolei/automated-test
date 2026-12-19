package com.dwl.model.domain.execution.port.testcase;


import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;

/**
 * 用例信息读模型
 * <p>
 * 执行管控域通过 TestCaseInfoPort 获得的最小用例信息，用于创建任务时的校验与详情展示
 *
 * @param id       用例 ID
 * @param caseNo   用例编号
 * @param caseName 用例名称
 * @param status   用例状态
 * @param source   用例来源
 * @Author ByDWL
 */
@Schema(description = """
        用例信息读模型
        
        执行管控域通过 TestCaseInfoPort 获得的最小用例信息，用于创建任务时的校验与详情展示
        """)
public record TestCaseInfo(
        @Schema(description = "用例 ID") Long id,
        @Schema(description = "用例编号") String caseNo,
        @Schema(description = "用例名称") String caseName,
        @Schema(description = "用例状态") String status,
        @Schema(description = "用例来源") String source
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
