package com.dwl.service.execution.application.assembler;

import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.execution.aggregate.ExecNode;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.entity.ExecutionStepResult;
import com.dwl.model.domain.execution.port.testcase.TestCaseInfo;
import com.dwl.service.execution.application.vo.execution.ExecutionStepVO;
import com.dwl.service.execution.application.vo.execution.TaskExecutionVO;
import com.dwl.service.execution.application.vo.node.ExecNodeVO;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Objects;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * 执行视图对象装配器
 * <p>
 * 集中节点、执行记录与步骤结果到 VO 的映射
 *
 * @Author ByDWL
 */
@Schema(description = """
        执行视图对象装配器
        
        集中节点、执行记录与步骤结果到 VO 的映射
        """)
public final class ExecutionVoAssembler {

    /**
     * 私有构造函数，防止实例化
     */
    private ExecutionVoAssembler() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 节点实体转视图对象
     *
     * @param node 节点聚合根
     * @return 节点视图对象
     */
    public static ExecNodeVO toVO(ExecNode node) {
        return BeanCopyUtils.copy(node, ExecNodeVO.class);
    }

    /**
     * 执行记录转视图对象
     *
     * @param execution 执行记录聚合根
     * @param caseInfo  用例信息，可为 null
     * @return 执行记录视图对象
     */
    public static TaskExecutionVO toVO(TaskExecution execution, TestCaseInfo caseInfo) {
        return BeanCopyUtils.copy(execution, TaskExecutionVO.class, (source, target) -> {
            target.setCaseNo(Objects.isNull(caseInfo) ? null : caseInfo.caseNo());
            target.setCaseName(Objects.isNull(caseInfo) ? null : caseInfo.caseName());
        });
    }

    /**
     * 步骤结果转视图对象
     *
     * @param stepResult 步骤结果实体
     * @return 步骤结果视图对象
     */
    public static ExecutionStepVO toVO(ExecutionStepResult stepResult) {
        return BeanCopyUtils.copy(stepResult, ExecutionStepVO.class);
    }
}
