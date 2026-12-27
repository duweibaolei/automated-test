package com.dwl.service.execution.application.service.dispatch;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.execution.warning.ExecutionWarningType;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.port.context.CaseExecutionContext;
import com.dwl.model.domain.execution.port.context.EnvironmentContext;
import com.dwl.model.domain.execution.port.context.ExecutableCase;
import com.dwl.model.domain.execution.port.environment.ExecutionEnvironmentPort;
import com.dwl.model.domain.execution.port.result.ExecutionVariable;
import com.dwl.model.domain.execution.port.task.TaskExecutionCommand;
import com.dwl.model.domain.execution.port.testcase.ExecutableCasePort;
import com.dwl.model.domain.test_management.port.login.TestLoginConfigPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static com.dwl.common.constant.execution.ExecutionConstant.CURRENT_SCHEMA_VERSION;
import static com.dwl.common.constant.execution.ExecutionConstant.TASK_CASE_MISSING_MESSAGE_PREFIX;

/**
 * 任务执行指令组装器
 * <p>
 * 把任务、执行记录、用例与环境上下文组装为节点执行指令，负责环境变量脱敏标记与登录配置挂载
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TaskExecutionCommandAssembler {

    /** 协作依赖：{@link TestLoginConfigPort} */
    private final TestLoginConfigPort testLoginConfigPort;
    /** 协作依赖：{@link ExecutableCasePort} */
    private final ExecutableCasePort executableCasePort;
    /** 协作依赖：{@link ExecutionEnvironmentPort} */
    private final ExecutionEnvironmentPort executionEnvironmentPort;

    /**
     * 读取可执行用例
     *
     * @param caseId 用例 ID
     * @return 可执行用例
     */
    public ExecutableCase requireExecutableCase(Long caseId) {
        return executableCasePort.findByIds(List.of(caseId)).stream()
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.TASK_CASE_INVALID,
                        TASK_CASE_MISSING_MESSAGE_PREFIX + caseId));
    }

    /**
     * 读取用例上下文
     *
     * @param caseId 用例 ID
     * @return 用例上下文，可为 null
     */
    public CaseExecutionContext findCaseContext(Long caseId) {
        return executionEnvironmentPort.findCaseContexts(List.of(caseId)).get(caseId);
    }

    /**
     * 组装执行指令
     *
     * @param testTask       测试任务
     * @param execution      执行记录
     * @param executableCase 可执行用例
     * @param caseContext    用例上下文，可为 null
     * @param environment    环境上下文
     * @return 执行指令
     */
    public TaskExecutionCommand build(TestTask testTask, TaskExecution execution,
                                      ExecutableCase executableCase,
                                      CaseExecutionContext caseContext,
                                      EnvironmentContext environment) {
        List<String> warnings = new ArrayList<>(
                Objects.isNull(caseContext) ? List.of() : caseContext.warnings());
        if (Objects.isNull(testTask.getEnvId())) {
            warnings.add(ExecutionWarningType.CASE_ENV_FALLBACK.getCode());
        }
        return new TaskExecutionCommand(
                testTask.getId(), execution.getId(), executableCase.caseId(),
                executableCase.caseNo(), executableCase.caseName(), environment.envId(),
                testTask.getBrowserType(), execution.getRetryIndex(), executableCase.steps(),
                CURRENT_SCHEMA_VERSION,
                environment.envCode(), environment.envName(), environment.baseUrl(),
                toVariables(environment), Objects.isNull(caseContext) ? null : caseContext.preCondition(),
                Objects.isNull(caseContext) ? null : caseContext.dataSetId(),
                Objects.isNull(caseContext) ? null : caseContext.dataSetName(),
                Objects.isNull(caseContext) ? Map.of() : caseContext.caseData(),
                List.copyOf(warnings),
                // 仅登录步骤下发账号配置；字典实时读取，调整后下一次派发即生效
                executableCase.hasLoginStep() ? testLoginConfigPort.load().orElse(null) : null);
    }

    /**
     * 环境变量转执行变量
     *
     * @param environment 环境上下文
     * @return 按变量键排序的执行变量
     */
    private List<ExecutionVariable> toVariables(EnvironmentContext environment) {
        if (Objects.isNull(environment.variables()) || environment.variables().isEmpty()) {
            return List.of();
        }
        Set<String> secretKeys = Objects.isNull(environment.secretKeys())
                ? Set.of() : Set.copyOf(environment.secretKeys());
        return environment.variables().entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.nullsLast(String::compareTo)))
                .map(entry -> new ExecutionVariable(entry.getKey(), entry.getValue(),
                        secretKeys.contains(entry.getKey())))
                .toList();
    }
}