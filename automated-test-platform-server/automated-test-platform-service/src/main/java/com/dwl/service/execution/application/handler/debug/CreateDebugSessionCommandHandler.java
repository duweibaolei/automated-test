package com.dwl.service.execution.application.handler.debug;

import com.dwl.common.enums.EnableStatus;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.execution.aggregate.DebugSession;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.port.context.CaseExecutionContext;
import com.dwl.model.domain.execution.port.context.EnvironmentContext;
import com.dwl.model.domain.execution.port.context.ExecutableCase;
import com.dwl.model.domain.execution.port.context.ExecutableStep;
import com.dwl.model.domain.execution.port.debug.DebugSessionDispatchPort;
import com.dwl.model.domain.execution.port.environment.ExecutionEnvironmentPort;
import com.dwl.model.domain.execution.port.result.ExecutionVariable;
import com.dwl.model.domain.execution.port.task.TaskExecutionCommand;
import com.dwl.model.domain.execution.port.testcase.ExecutableCasePort;
import com.dwl.model.domain.execution.repository.DebugSessionRepository;
import com.dwl.model.domain.execution.repository.TaskExecutionRepository;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.security.util.SecurityUtil;
import com.dwl.service.execution.application.command.debug.CreateDebugSessionCommand;
import com.dwl.service.execution.application.service.node.ExecNodeSelector;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

import static com.dwl.common.constant.execution.ExecutionConstant.CURRENT_SCHEMA_VERSION;

/**
 * 创建单步调试会话命令处理器
 * <p>
 * 由执行记录推导任务、用例、环境、节点与步骤，先落库 CREATED 会话再投递调试执行指令；
 * 投递成功后会话转为 RUNNING，投递失败则置为 FAILED 后原样抛出。
 * 调试数据独立存储，绝不写入任务执行记录与执行步骤结果
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        创建单步调试会话命令处理器
        
        由执行记录推导任务、用例、环境、节点与步骤，先落库 CREATED 会话再投递调试执行指令；投递成功后会话转为 RUNNING，投递失败则置为 FAILED 后原样抛出。调试数据独立存储，绝不写入任务执行记录与执行步骤结果
        """)
public class CreateDebugSessionCommandHandler {

    /**
     * 调试会话硬上限分钟数
     */
    private static final int HARD_TIMEOUT_MINUTES = 30;

    /**
     * 调试指令的重试序号固定为首次
     */
    private static final int DEBUG_RETRY_INDEX = 0;

    private final DebugSessionRepository debugSessionRepository;
    private final TaskExecutionRepository taskExecutionRepository;
    private final TestTaskRepository testTaskRepository;
    private final ExecutableCasePort executableCasePort;
    private final ExecutionEnvironmentPort executionEnvironmentPort;
    private final ExecNodeSelector execNodeSelector;
    private final DebugSessionDispatchPort debugSessionDispatchPort;

    /**
     * 处理创建单步调试会话命令
     *
     * @param command 创建单步调试会话命令
     * @return 调试会话 ID
     */
    // 投递失败时仍需保留 FAILED 状态，因此异常不触发回滚
    @Transactional(noRollbackFor = Exception.class)
    public Long handle(CreateDebugSessionCommand command) {
        TaskExecution execution = taskExecutionRepository.findById(command.getExecutionId());
        if (Objects.isNull(execution)) {
            throw new BusinessException(ErrorCode.EXECUTION_NOT_FOUND,
                    "执行记录不存在：" + command.getExecutionId());
        }
        TestTask testTask = testTaskRepository.findById(execution.getTaskId());
        if (Objects.isNull(testTask)) {
            throw new BusinessException(ErrorCode.EXECUTION_NOT_FOUND,
                    "执行记录关联的任务不存在：" + execution.getTaskId());
        }

        ExecutableCase executableCase = executableCasePort.findByIds(List.of(execution.getCaseId()))
                .stream()
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.CASE_NOT_FOUND,
                        "用例不存在或已删除：" + execution.getCaseId()));
        CaseExecutionContext caseContext = executionEnvironmentPort
                .findCaseContexts(List.of(execution.getCaseId()))
                .get(execution.getCaseId());
        EnvironmentContext environment = resolveEnvironment(testTask, caseContext);

        ExecNodeSelector.Candidate candidate = execNodeSelector.candidates(testTask.getBrowserType())
                .stream()
                .filter(item -> item.headroom() > 0)
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.EXEC_NODE_UNAVAILABLE,
                        "无可用执行节点，无法发起单步调试"));

        List<ExecutableStep> steps = Objects.isNull(executableCase.steps())
                ? List.of() : executableCase.steps();
        DebugSession session = DebugSession.create(execution.getId(), execution.getTaskId(),
                execution.getCaseId(), executableCase.caseName(), candidate.nodeId(), steps.size(),
                LocalDateTime.now().plusMinutes(HARD_TIMEOUT_MINUTES), SecurityUtil.getCurrentUserId());
        debugSessionRepository.save(session);

        TaskExecutionCommand executionCommand = buildCommand(execution, executableCase, steps,
                caseContext, environment, testTask.getBrowserType());
        try {
            debugSessionDispatchPort.dispatch(executionCommand, candidate.nodeId(), session.getId());
        } catch (RuntimeException e) {
            session.fail("调试执行指令投递失败");
            debugSessionRepository.save(session);
            log.error("调试执行指令投递失败：sessionId={}, executionId={}, nodeId={}",
                    session.getId(), execution.getId(), candidate.nodeId(), e);
            throw e;
        }
        session.start();
        debugSessionRepository.save(session);
        log.info("调试会话已启动：id={}，executionId={}，nodeId={}，totalSteps={}",
                session.getId(), execution.getId(), candidate.nodeId(), steps.size());
        return session.getId();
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
    private EnvironmentContext resolveEnvironment(TestTask testTask, CaseExecutionContext caseContext) {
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
     * 组装调试执行指令
     *
     * @param execution      执行记录
     * @param executableCase 可执行用例
     * @param steps          有序步骤列表
     * @param caseContext    用例上下文，可为 null
     * @param environment    环境上下文
     * @param browserType    浏览器类型
     * @return 执行指令
     */
    private TaskExecutionCommand buildCommand(TaskExecution execution, ExecutableCase executableCase,
                                              List<ExecutableStep> steps,
                                              CaseExecutionContext caseContext,
                                              EnvironmentContext environment, String browserType) {
        return new TaskExecutionCommand(
                execution.getTaskId(), execution.getId(), execution.getCaseId(),
                executableCase.caseNo(), executableCase.caseName(), environment.envId(),
                browserType, DEBUG_RETRY_INDEX, steps, CURRENT_SCHEMA_VERSION,
                environment.envCode(), environment.envName(), environment.baseUrl(),
                toVariables(environment), Objects.isNull(caseContext) ? null : caseContext.preCondition(),
                Objects.isNull(caseContext) ? null : caseContext.dataSetId(),
                Objects.isNull(caseContext) ? null : caseContext.dataSetName(),
                Objects.isNull(caseContext) ? Map.of() : caseContext.caseData(), List.of());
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
