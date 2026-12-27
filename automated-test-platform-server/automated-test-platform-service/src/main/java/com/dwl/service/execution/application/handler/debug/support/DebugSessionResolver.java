package com.dwl.service.execution.application.handler.debug.support;

import com.dwl.common.enums.EnableStatus;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.port.context.CaseExecutionContext;
import com.dwl.model.domain.execution.port.context.EnvironmentContext;
import com.dwl.model.domain.execution.port.context.ExecutableCase;
import com.dwl.model.domain.execution.port.environment.ExecutionEnvironmentPort;
import com.dwl.model.domain.execution.port.testcase.ExecutableCasePort;
import com.dwl.model.domain.execution.repository.TaskExecutionRepository;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.service.execution.application.service.node.ExecNodeSelector;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 调试会话上下文解析器
 * <p>
 * 由执行记录读取任务、用例、环境与执行节点，供创建单步调试会话编排使用
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DebugSessionResolver {

    /** 协作依赖：{@link TaskExecutionRepository} */
    private final TaskExecutionRepository taskExecutionRepository;
    /** 协作依赖：{@link TestTaskRepository} */
    private final TestTaskRepository testTaskRepository;
    /** 协作依赖：{@link ExecutableCasePort} */
    private final ExecutableCasePort executableCasePort;
    /** 协作依赖：{@link ExecutionEnvironmentPort} */
    private final ExecutionEnvironmentPort executionEnvironmentPort;
    /** 协作依赖：{@link ExecNodeSelector} */
    private final ExecNodeSelector execNodeSelector;

    /**
     * 读取执行记录
     *
     * @param executionId 执行记录 ID
     * @return 执行记录
     */
    public TaskExecution requireExecution(Long executionId) {
        TaskExecution execution = taskExecutionRepository.findById(executionId);
        if (Objects.isNull(execution)) {
            throw new BusinessException(ErrorCode.EXECUTION_NOT_FOUND,
                    "执行记录不存在：" + executionId);
        }
        return execution;
    }

    /**
     * 读取执行记录关联的任务
     *
     * @param execution 执行记录
     * @return 测试任务
     */
    public TestTask requireTask(TaskExecution execution) {
        TestTask testTask = testTaskRepository.findById(execution.getTaskId());
        if (Objects.isNull(testTask)) {
            throw new BusinessException(ErrorCode.EXECUTION_NOT_FOUND,
                    "执行记录关联的任务不存在：" + execution.getTaskId());
        }
        return testTask;
    }

    /**
     * 读取可执行用例
     *
     * @param caseId 用例 ID
     * @return 可执行用例
     */
    public ExecutableCase requireExecutableCase(Long caseId) {
        return executableCasePort.findByIds(List.of(caseId))
                .stream()
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.CASE_NOT_FOUND,
                        "用例不存在或已删除：" + caseId));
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
     * 解析调试执行环境
     * <p>
     * 任务环境优先，未配置时回退用例环境；环境缺失或停用直接拒绝
     *
     * @param testTask    任务聚合根
     * @param caseContext 用例上下文，可为 null
     * @return 环境上下文
     */
    public EnvironmentContext resolveEnvironment(TestTask testTask, CaseExecutionContext caseContext) {
        Long envId = Objects.nonNull(testTask.getEnvId())
                ? testTask.getEnvId() : (Objects.isNull(caseContext) ? null : caseContext.envId());
        if (Objects.isNull(envId)) {
            throw new BusinessException(ErrorCode.TASK_ENV_NOT_CONFIGURED, "调试需要配置执行环境");
        }
        EnvironmentContext environment = executionEnvironmentPort.findEnvironment(envId).orElse(null);
        if (Objects.isNull(environment)) {
            throw new BusinessException(ErrorCode.TASK_ENV_NOT_CONFIGURED,
                    "执行环境不存在或已删除：" + envId);
        }
        if (!EnableStatus.isEnabled(environment.status())) {
            throw new BusinessException(ErrorCode.TASK_ENV_DISABLED, "执行环境已禁用：" + envId);
        }
        if (!StringUtils.isNotNull(environment.baseUrl())) {
            throw new BusinessException(ErrorCode.TASK_ENV_NOT_CONFIGURED,
                    "执行环境缺少基础 URL：" + envId);
        }
        return environment;
    }

    /**
     * 选择有余量的执行节点
     *
     * @param browserType 浏览器类型
     * @return 选中节点
     */
    public ExecNodeSelector.Candidate requireCandidate(String browserType) {
        return execNodeSelector.candidates(browserType)
                .stream()
                .filter(item -> item.headroom() > 0)
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.EXEC_NODE_UNAVAILABLE,
                        "无可用执行节点，无法发起单步调试"));
    }
}