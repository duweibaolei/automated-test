package com.dwl.model.domain.execution.port.context;

import com.dwl.common.enums.execution.ActionType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Objects;

/**
 * 可执行用例读模型
 * <p>
 * 执行域触发任务时获得的用例定义，含用例标识与按序号排列的步骤
 *
 * @param caseId   用例 ID
 * @param caseNo   用例编号
 * @param caseName 用例名称
 * @param steps    步骤列表
 * @Author ByDWL
 */
@Schema(description = """
        可执行用例读模型
        
        执行域触发任务时获得的用例定义，含用例标识与按序号排列的步骤
        """)
public record ExecutableCase(
        @Schema(description = "用例 ID") Long caseId,
        @Schema(description = "用例编号") String caseNo,
        @Schema(description = "用例名称") String caseName,
        @Schema(description = "步骤列表") List<ExecutableStep> steps
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 判断用例步骤中是否包含登录动作
     *
     * @return 存在登录步骤时返回 true
     */
    public boolean hasLoginStep() {
        if (Objects.isNull(steps)) {
            return false;
        }
        return steps.stream().anyMatch(step -> Objects.nonNull(step)
                && ActionType.LOGIN.getCode().equals(step.actionType()));
    }
}