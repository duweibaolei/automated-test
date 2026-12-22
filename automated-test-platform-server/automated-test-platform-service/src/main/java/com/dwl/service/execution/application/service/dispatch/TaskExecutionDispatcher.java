package com.dwl.service.execution.application.service.dispatch;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.execution.ExecutionTaskStatus;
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
import com.dwl.model.domain.execution.port.task.TaskExecutionDispatchPort;
import com.dwl.model.domain.execution.port.testcase.ExecutableCasePort;
import com.dwl.model.domain.execution.repository.TaskExecutionRepository;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.model.domain.test_management.port.login.TestLoginConfigPort;
import com.dwl.service.execution.application.service.node.ExecNodeSelector;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

import static com.dwl.common.constant.execution.ExecutionConstant.*;

/**
 * 任务执行指令派发器
 * <p>
 * 按任务剩余并发额度派发尚未派发的待执行记录：派发前把执行记录置为 running 并落库，
 * 使「已派发未回传」计入在飞数量，避免超出 `test_task.concurrency`。
 * 节点选点、用例与环境上下文读取由 {@link ExecutionDispatchPlanner} 在任务行锁之外完成，
 * 加锁事务内只做任务状态校验与逐条条件认领；指令实际发送由投递端口延迟到事务提交后，
 * 锁窗口不再覆盖跨域查询与 MQ 发送耗时。
 * 暂停期间不派发，结果回传后由进度聚合器重新给出剩余额度，恢复时补派发
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TaskExecutionDispatcher {

    private final TestTaskRepository testTaskRepository;
    private final TaskExecutionRepository taskExecutionRepository;
    private final ExecutableCasePort executableCasePort;
    private final ExecutionEnvironmentPort executionEnvironmentPort;
    private final TaskExecutionDispatchPort taskExecutionDispatchPort;
    private final ExecutionDispatchPlanner executionDispatchPlanner;
    private final TestLoginConfigPort testLoginConfigPort;

    /**
     * 按任务 ID 派发未派发的执行记录
     *
     * @param taskId 任务 ID
     * @param limit  本次最多派发条数
     * @return 实际派发条数
     */
    @Transactional(rollbackFor = Exception.class)
    public int dispatchPending(Long taskId, int limit) {
        if (limit <= 0) {
            return 0;
        }
        TestTask testTask = testTaskRepository.findById(taskId);
        if (Objects.isNull(testTask)) {
            log.warn("跳过派发，任务不存在：taskId={}", taskId);
            return 0;
        }
        return dispatchPending(testTask, limit);
    }

    /**
     * 按任务聚合根派发未派发的执行记录
     * <p>
     * 仅 running 任务会派发；暂停、取消或已结束的任务不派发；无可用节点时保留 pending 并告警
     *
     * @param testTask 任务聚合根
     * @param limit    本次最多派发条数
     * @return 实际派发条数
     */
    @Transactional(rollbackFor = Exception.class)
    public int dispatchPending(TestTask testTask, int limit) {
        return dispatchPending(testTask, limit, false);
    }

    /**
     * 按任务聚合根派发，可选无节点时直接拒绝
     * <p>
     * requireNode=true 用于触发首批派发：无可用节点时抛 3010，由触发事务回滚使任务保持 pending，
     * 给调用方确定反馈；requireNode=false 用于结果回传后的补派发，无节点时保留 pending 并告警，
     * 避免把已受理的结果一起回滚
     *
     * @param testTask    任务聚合根
     * @param limit       本次最多派发条数
     * @param requireNode 无可用节点时是否直接拒绝
     * @return 实际派发条数
     */
    @Transactional(rollbackFor = Exception.class)
    public int dispatchPending(TestTask testTask, int limit, boolean requireNode) {
        if (Objects.isNull(testTask) || limit <= 0
                || !ExecutionTaskStatus.RUNNING.getCode().equals(testTask.getStatus())) {
            return 0;
        }
        List<TaskExecution> pending = taskExecutionRepository
                .findByTaskIdAndAttemptNo(testTask.getId(),
                        Objects.isNull(testTask.getAttemptNo()) ? 1 : testTask.getAttemptNo()).stream()
                .filter(execution -> ExecutionTaskStatus.PENDING.getCode().equals(execution.getStatus()))
                .limit(limit)
                .toList();
        if (pending.isEmpty()) {
            return 0;
        }

        /* 节点选点、用例与环境上下文读取全部提前到任务行锁之外：这些查询涉及 Redis 运行态、
         * 跨域用例与环境数据，放在锁内会把行锁窗口拉长到全部 I/O 结束；
         * 校验报错延后到加锁后执行，保证取消收敛语义不受提前抛错影响
         */
        DispatchPlan plan = executionDispatchPlanner.plan(testTask, pending, requireNode);

        /* 二次校验：取消事务可能在本次读取执行记录之前已提交任务取消，此时它看不到本批记录，
         * 若继续投递会出现「任务已取消、执行记录仍回传终态」。加行锁读任务与取消的状态更新
         * 串行化：取消先提交则此处看到非 running 放弃投递；派发先提交则取消方在其后能读到记录
         */
        TestTask currentTask = testTaskRepository.findByIdForUpdate(testTask.getId());
        if (Objects.isNull(currentTask)
                || !ExecutionTaskStatus.RUNNING.getCode().equals(currentTask.getStatus())) {
            cancelUndispatchedIfCancelled(testTask.getId(), currentTask, pending);
            return 0;
        }
        if (plan.nodeUnavailable()) {
            if (requireNode) {
                throw new BusinessException(ErrorCode.EXEC_NODE_UNAVAILABLE,
                        "无可用执行节点，任务保持待执行");
            }
            log.warn(NO_AVAILABLE_NODE_LOG,
                    testTask.getId(), pending.size() - plan.items().size());
        }
        if (plan.items().isEmpty()) {
            return 0;
        }
        executionDispatchPlanner.validate(plan);
        return claimAndDispatch(testTask, plan);
    }

    /**
     * 逐条条件认领并投递
     * <p>
     * 只做执行记录状态推进与条件认领更新，指令交由投递端口在事务提交后发送；
     * 未认领到说明已被其他派发方抢先，跳过投递避免同一用例重复执行
     *
     * @param testTask 任务聚合根
     * @param plan     派发计划
     * @return 实际认领并投递的条数
     */
    private int claimAndDispatch(TestTask testTask, DispatchPlan plan) {
        int dispatched = 0;
        for (DispatchPlan.PreparedDispatch item : plan.items()) {
            TaskExecution execution = item.execution();
            execution.setNodeId(item.nodeId());
            execution.start();
            // 条件认领：巡检与结果驱动派发可能并发命中同一 pending 记录，未认领到则跳过投递
            if (!taskExecutionRepository.claimForDispatch(execution)) {
                log.info("执行记录已被认领，跳过派发：executionId={}", execution.getId());
                continue;
            }
            dispatched++;
            taskExecutionDispatchPort.dispatch(buildCommand(testTask, execution,
                    item.executableCase(), item.caseContext(), item.environment()));
        }
        log.info("任务执行记录已派发：taskId={}，count={}", testTask.getId(), dispatched);
        return dispatched;
    }

    /**
     * 任务已取消时把本批未派发记录收敛为取消
     * <p>
     * 取消事务可能未读到本批记录，若只放弃投递会留下永久 pending；暂停等其他非运行状态
     * 保留 pending，恢复后仍可派发
     *
     * @param taskId      任务 ID
     * @param currentTask 加锁读到的任务，可为 null
     * @param pending     本批待派发记录
     */
    private void cancelUndispatchedIfCancelled(Long taskId, TestTask currentTask, List<TaskExecution> pending) {
        boolean cancelled = Objects.nonNull(currentTask)
                && ExecutionTaskStatus.CANCELLED.getCode().equals(currentTask.getStatus());
        if (cancelled) {
            for (TaskExecution execution : pending) {
                execution.cancel();
                taskExecutionRepository.cancelIfActive(execution);
            }
        }
        log.info("任务非运行状态，跳过派发：taskId={}，status={}，count={}",
                taskId, Objects.isNull(currentTask) ? null : currentTask.getStatus(), pending.size());
    }

    /**
     * 延迟派发一条重试执行记录
     * <p>
     * 选点成功后执行记录置 running 并计入在飞额度，指令进入延迟队列；无可用节点时返回 false，
     * 由调用方把重试记录置为终态，避免任务永久停在 pending
     *
     * @param taskId      任务 ID
     * @param executionId 重试执行记录 ID
     * @param delayMs     退避毫秒数
     * @return 已排入延迟队列返回 true
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean dispatchRetry(Long taskId, Long executionId, long delayMs) {
        TestTask testTask = testTaskRepository.findById(taskId);
        if (Objects.isNull(testTask)
                || !ExecutionTaskStatus.RUNNING.getCode().equals(testTask.getStatus())) {
            log.warn("跳过重试派发，任务未运行：taskId={}，executionId={}",
                    taskId, executionId);
            return false;
        }
        TaskExecution execution = taskExecutionRepository.findById(executionId);
        if (Objects.isNull(execution)
                || !ExecutionTaskStatus.PENDING.getCode().equals(execution.getStatus())) {
            log.warn("跳过重试派发，执行记录不处于待执行状态：executionId={}", executionId);
            return false;
        }
        List<Long> caseIds = List.of(execution.getCaseId());
        ExecutableCase executableCase = executableCasePort.findByIds(caseIds).stream()
                .findFirst().orElse(null);
        if (Objects.isNull(executableCase)) {
            throw new BusinessException(ErrorCode.TASK_CASE_INVALID,
                    TASK_CASE_MISSING_MESSAGE_PREFIX + execution.getCaseId());
        }
        CaseExecutionContext caseContext = executionEnvironmentPort.findCaseContexts(caseIds)
                .get(execution.getCaseId());
        EnvironmentContext environment = executionDispatchPlanner.requireEnvironment(
                testTask, execution.getCaseId(), caseContext);

        ExecNodeSelector.Candidate candidate = executionDispatchPlanner.pickNode(testTask.getBrowserType());
        if (Objects.isNull(candidate)) {
            log.warn("跳过重试派发，无可用执行节点：taskId={}，executionId={}",
                    taskId, executionId);
            return false;
        }
        execution.setNodeId(candidate.nodeId());
        execution.scheduleRetry();
        taskExecutionRepository.save(execution);
        taskExecutionDispatchPort.dispatchDelayed(buildCommand(testTask, execution,
                executableCase, caseContext, environment), delayMs);
        log.info("任务执行重试已调度：taskId={}，executionId={}，retryIndex={}，nodeId={}，delayMs={}",
                taskId, executionId, execution.getRetryIndex(), candidate.nodeId(), delayMs);
        return true;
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
    private TaskExecutionCommand buildCommand(TestTask testTask, TaskExecution execution,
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
