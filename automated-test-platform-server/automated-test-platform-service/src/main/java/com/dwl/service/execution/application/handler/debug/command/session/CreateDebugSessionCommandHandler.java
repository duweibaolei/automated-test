package com.dwl.service.execution.application.handler.debug.command.session;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.aggregate.DebugSession;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.port.context.CaseExecutionContext;
import com.dwl.model.domain.execution.port.context.EnvironmentContext;
import com.dwl.model.domain.execution.port.context.ExecutableCase;
import com.dwl.model.domain.execution.port.context.ExecutableStep;
import com.dwl.model.domain.execution.port.debug.DebugSessionDispatchPort;
import com.dwl.model.domain.execution.port.result.ExecutionVariable;
import com.dwl.model.domain.execution.port.task.TaskExecutionCommand;
import com.dwl.model.domain.execution.repository.DebugSessionRepository;
import com.dwl.model.domain.test_management.port.login.TestLoginConfigPort;
import com.dwl.security.util.SecurityUtil;
import com.dwl.service.execution.application.command.debug.CreateDebugSessionCommand;
import com.dwl.service.execution.application.handler.debug.support.DebugSessionResolver;
import com.dwl.service.execution.application.service.node.ExecNodeSelector;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

import static com.dwl.common.constant.execution.ExecutionConstant.*;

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
public class CreateDebugSessionCommandHandler {

    /** 协作依赖：{@link DebugSessionRepository} */
    private final DebugSessionRepository debugSessionRepository;
    /** 协作依赖：{@link DebugSessionDispatchPort} */
    private final DebugSessionDispatchPort debugSessionDispatchPort;
    /** 协作依赖：{@link TestLoginConfigPort} */
    private final TestLoginConfigPort testLoginConfigPort;
    /** 协作依赖：{@link DebugSessionResolver} */
    private final DebugSessionResolver debugSessionResolver;

    /**
     * 处理创建单步调试会话命令
     *
     * @param command 创建单步调试会话命令
     * @return 调试会话 ID
     */
    // 投递失败时仍需保留 FAILED 状态，因此异常不触发回滚
    @Transactional(noRollbackFor = Exception.class)
    public Long handle(CreateDebugSessionCommand command) {
        TaskExecution execution = debugSessionResolver.requireExecution(command.getExecutionId());
        TestTask testTask = debugSessionResolver.requireTask(execution);
        ExecutableCase executableCase = debugSessionResolver.requireExecutableCase(execution.getCaseId());
        CaseExecutionContext caseContext = debugSessionResolver.findCaseContext(execution.getCaseId());
        EnvironmentContext environment = debugSessionResolver.resolveEnvironment(testTask, caseContext);
        ExecNodeSelector.Candidate candidate = debugSessionResolver.requireCandidate(testTask.getBrowserType());
        List<ExecutableStep> steps = Objects.isNull(executableCase.steps())
                ? List.of() : executableCase.steps();
        DebugSession session = DebugSession.create(execution.getId(), execution.getTaskId(),
                execution.getCaseId(), executableCase.caseName(), candidate.nodeId(), steps.size(),
                LocalDateTime.now().plusMinutes(DEBUG_HARD_TIMEOUT_MINUTES), SecurityUtil.getCurrentUserId());
        debugSessionRepository.save(session);
        TaskExecutionCommand executionCommand = buildCommand(execution, executableCase, steps,
                caseContext, environment, testTask.getBrowserType());
        dispatchSession(session, execution, executionCommand, candidate.nodeId());
        session.start();
        debugSessionRepository.save(session);
        log.info("调试会话已启动：id={}，executionId={}，nodeId={}，totalSteps={}",
                session.getId(), execution.getId(), candidate.nodeId(), steps.size());
        return session.getId();
    }

    /**
     * 投递调试执行指令；投递失败时把会话标记为失败并重新抛出异常
     *
     * @param session          调试会话
     * @param execution        执行记录
     * @param executionCommand 调试执行指令
     * @param nodeId           执行节点 ID
     */
    private void dispatchSession(DebugSession session, TaskExecution execution,
                                 TaskExecutionCommand executionCommand, Long nodeId) {
        try {
            debugSessionDispatchPort.dispatch(executionCommand, nodeId, session.getId());
        } catch (RuntimeException e) {
            session.fail("调试执行指令投递失败");
            debugSessionRepository.save(session);
            log.error("调试执行指令投递失败：sessionId={}, executionId={}, nodeId={}",
                    session.getId(), execution.getId(), nodeId, e);
            throw e;
        }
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
                Objects.isNull(caseContext) ? Map.of() : caseContext.caseData(), List.of(),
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