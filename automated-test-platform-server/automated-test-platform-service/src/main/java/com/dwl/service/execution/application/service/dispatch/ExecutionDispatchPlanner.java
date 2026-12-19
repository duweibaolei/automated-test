package com.dwl.service.execution.application.service.dispatch;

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
import com.dwl.service.execution.application.service.node.ExecNodeSelector;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.dwl.common.constant.execution.ExecutionConstant.*;

/**
 * 执行派发准备器
 * <p>
 * 在任务行锁之外完成节点选点、用例与环境上下文读取，输出可直接认领的派发计划。
 * 用例缺失与环境不可用的抛错延后到加锁后由 {@link #validate(DispatchPlan)} 执行，
 * 保证「任务已取消时把本批未派发记录收敛为取消」的语义不被提前抛错打断；
 * 加锁事务内只剩状态校验、校验报错与逐条条件认领，避免 Redis 运行态与跨域用例读取
 * 把任务行锁窗口拉长到全部 I/O 结束
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        执行派发准备器
        
        在任务行锁之外完成节点选点、用例与环境上下文读取，输出可直接认领的派发计划；用例缺失与环境不可用的抛错延后到加锁校验阶段，加锁事务内只做状态校验、校验报错与逐条条件认领
        """)
public class ExecutionDispatchPlanner {

    /**
     * 心跳并发滞后告警阈值：数据库在飞数 - 心跳上报 inFlight 超过该值即告警
     */
    private static final int IN_FLIGHT_LAG_ALERT_THRESHOLD = 1;

    private final TaskExecutionRepository taskExecutionRepository;
    private final ExecutableCasePort executableCasePort;
    private final ExecutionEnvironmentPort executionEnvironmentPort;
    private final ExecNodeSelector execNodeSelector;

    /**
     * 组装派发计划
     * <p>
     * 先按节点余量分配节点，再为分配到节点的记录读取用例、用例上下文与环境；
     * 读取失败或不存在的记录不在本方法抛错，由加锁后的 {@link #validate(DispatchPlan)} 统一判断
     *
     * @param testTask    任务聚合根
     * @param pending     本批待派发记录
     * @param requireNode 无可用节点时是否要求调用方拒绝
     * @return 派发计划
     */
    public DispatchPlan plan(TestTask testTask, List<TaskExecution> pending, boolean requireNode) {
        NodeSelection selection = assignNodes(testTask, pending, requireNode);
        if (selection.assignment().isEmpty()) {
            return new DispatchPlan(List.of(), selection.nodeUnavailable());
        }
        List<TaskExecution> dispatchable = pending.stream()
                .filter(execution -> selection.assignment().containsKey(execution.getId()))
                .toList();
        List<Long> caseIds = dispatchable.stream().map(TaskExecution::getCaseId).distinct().toList();
        Map<Long, ExecutableCase> caseMap = executableCasePort.findByIds(caseIds).stream()
                .collect(Collectors.toMap(ExecutableCase::caseId, Function.identity(),
                        (existing, ignored) -> existing));
        Map<Long, CaseExecutionContext> caseContexts = executionEnvironmentPort.findCaseContexts(caseIds);
        Map<Long, EnvironmentContext> environmentCache = new HashMap<>();
        List<DispatchPlan.PreparedDispatch> items = new ArrayList<>(dispatchable.size());
        for (TaskExecution execution : dispatchable) {
            CaseExecutionContext caseContext = caseContexts.get(execution.getCaseId());
            Long envId = resolveEnvIdQuietly(testTask, caseContext);
            EnvironmentContext environment = Objects.isNull(envId) ? null
                    : environmentCache.computeIfAbsent(envId,
                    id -> executionEnvironmentPort.findEnvironment(id).orElse(null));
            items.add(new DispatchPlan.PreparedDispatch(execution,
                    selection.assignment().get(execution.getId()), caseMap.get(execution.getCaseId()),
                    caseContext, environment, Objects.nonNull(envId)));
        }
        return new DispatchPlan(List.copyOf(items), selection.nodeUnavailable());
    }

    /**
     * 校验派发计划
     * <p>
     * 与原先在派发循环中即时校验的效果一致：全部记录校验通过后才进入条件认领，
     * 任一记录不合法整体抛错，事务回滚后本批记录仍保持待派发
     *
     * @param plan 派发计划
     */
    public void validate(DispatchPlan plan) {
        List<Long> missingIds = plan.items().stream()
                .filter(item -> Objects.isNull(item.executableCase()))
                .map(item -> item.execution().getCaseId())
                .distinct()
                .toList();
        if (!missingIds.isEmpty()) {
            throw new BusinessException(ErrorCode.TASK_CASE_INVALID,
                    TASK_CASE_MISSING_MESSAGE_PREFIX + missingIds);
        }
        for (DispatchPlan.PreparedDispatch item : plan.items()) {
            if (!item.envResolved()) {
                throw new BusinessException(ErrorCode.TASK_ENV_NOT_CONFIGURED,
                        TASK_ENV_NOT_CONFIGURED_MESSAGE);
            }
            validateEnvironment(item.execution().getCaseId(), item.environment());
        }
    }

    /**
     * 选择当前最空闲且仍有余量的节点
     *
     * @param browserType 浏览器类型
     * @return 选中节点，无可用时返回 null
     */
    public ExecNodeSelector.Candidate pickNode(String browserType) {
        return pickNode(execNodeSelector.candidates(browserType), new HashMap<>());
    }

    /**
     * 解析并校验用例生效环境
     *
     * @param testTask    测试任务
     * @param caseId      用例 ID
     * @param caseContext 用例上下文，可为 null
     * @return 校验通过的环境上下文
     */
    public EnvironmentContext requireEnvironment(TestTask testTask, Long caseId,
                                                 CaseExecutionContext caseContext) {
        Long envId = resolveEnvId(testTask, caseContext);
        EnvironmentContext environment = executionEnvironmentPort.findEnvironment(envId).orElse(null);
        validateEnvironment(caseId, environment);
        return environment;
    }

    /**
     * 为待派发记录分配执行节点
     * <p>
     * 批内维护已分配计数，使同一批不会把单节点压过 `maxConcurrent - inFlight`；
     * 无可用节点时只记录标记，是否抛错由加锁后的调用方决定
     *
     * @param testTask    任务聚合根
     * @param pending     待派发记录
     * @param requireNode 无节点时调用方是否要求拒绝
     * @return 节点分配结果
     */
    private NodeSelection assignNodes(TestTask testTask, List<TaskExecution> pending, boolean requireNode) {
        List<ExecNodeSelector.Candidate> candidates = execNodeSelector.candidates(testTask.getBrowserType());
        Map<Long, Integer> assigned = new HashMap<>();
        Map<Long, Long> nodeAssignment = new LinkedHashMap<>();
        boolean nodeUnavailable = false;
        for (TaskExecution execution : pending) {
            ExecNodeSelector.Candidate candidate = pickNode(candidates, assigned);
            if (Objects.isNull(candidate)) {
                nodeUnavailable = true;
                break;
            }
            assigned.merge(candidate.nodeId(), 1, Integer::sum);
            nodeAssignment.put(execution.getId(), candidate.nodeId());
        }
        if (nodeUnavailable && !requireNode) {
            log.warn(NO_AVAILABLE_NODE_LOG,
                    testTask.getId(), pending.size() - nodeAssignment.size());
        }
        reportInFlightLag(testTask.getId(), candidates);
        return new NodeSelection(nodeAssignment, nodeUnavailable);
    }

    /**
     * 记录心跳 inFlight 与数据库在飞数的偏差
     * <p>
     * 心跳默认 3 秒一次，派发瞬间 Redis 余量可能落后于数据库，本方法只做观测与告警，
     * 不改变派发决策；偏差持续出现时再评估 Redis 原子配额方案
     *
     * @param taskId     任务 ID
     * @param candidates 本轮候选节点
     */
    private void reportInFlightLag(Long taskId, List<ExecNodeSelector.Candidate> candidates) {
        if (candidates.isEmpty()) {
            return;
        }
        List<Long> nodeIds = candidates.stream().map(ExecNodeSelector.Candidate::nodeId).toList();
        Map<Long, Integer> runningCounts;
        try {
            runningCounts = taskExecutionRepository.countRunningByNodeIds(nodeIds);
        } catch (Exception e) {
            log.warn("节点并发偏差统计失败，已忽略：taskId={}", taskId, e);
            return;
        }
        for (ExecNodeSelector.Candidate candidate : candidates) {
            int running = runningCounts.getOrDefault(candidate.nodeId(), 0);
            int lag = running - candidate.inFlight();
            if (lag > IN_FLIGHT_LAG_ALERT_THRESHOLD) {
                log.warn("节点心跳并发滞后，派发余量可能高估：taskId={}, nodeId={}, nodeName={}, "
                                + "dbRunning={}, heartbeatInFlight={}, maxConcurrent={}, lag={}",
                        taskId, candidate.nodeId(), candidate.nodeName(), running,
                        candidate.inFlight(), candidate.maxConcurrent(), lag);
            }
        }
    }

    /**
     * 选择当前最空闲且仍有余量的节点
     *
     * @param candidates 候选节点
     * @param assigned   本批已分配计数
     * @return 选中节点，无可用时返回 null
     */
    private ExecNodeSelector.Candidate pickNode(List<ExecNodeSelector.Candidate> candidates,
                                                Map<Long, Integer> assigned) {
        return candidates.stream()
                .filter(candidate -> candidate.headroom() - assigned.getOrDefault(candidate.nodeId(), 0) > 0)
                .min(Comparator.comparingInt((ExecNodeSelector.Candidate candidate) ->
                                candidate.inFlight() + assigned.getOrDefault(candidate.nodeId(), 0))
                        .thenComparing(ExecNodeSelector.Candidate::nodeId))
                .orElse(null);
    }

    /**
     * 静默解析用例生效的环境 ID
     *
     * @param testTask    测试任务
     * @param caseContext 用例上下文，可为 null
     * @return 环境 ID，任务与用例均未配置时返回 null
     */
    private Long resolveEnvIdQuietly(TestTask testTask, CaseExecutionContext caseContext) {
        if (Objects.nonNull(testTask.getEnvId())) {
            return testTask.getEnvId();
        }
        return Objects.isNull(caseContext) ? null : caseContext.envId();
    }

    /**
     * 解析用例生效的环境 ID
     *
     * @param testTask    测试任务
     * @param caseContext 用例上下文，可为 null
     * @return 环境 ID
     */
    private Long resolveEnvId(TestTask testTask, CaseExecutionContext caseContext) {
        Long envId = resolveEnvIdQuietly(testTask, caseContext);
        if (Objects.isNull(envId)) {
            throw new BusinessException(ErrorCode.TASK_ENV_NOT_CONFIGURED,
                    TASK_ENV_NOT_CONFIGURED_MESSAGE);
        }
        return envId;
    }

    /**
     * 校验环境可用性
     *
     * @param caseId      用例 ID
     * @param environment 环境上下文
     */
    private void validateEnvironment(Long caseId, EnvironmentContext environment) {
        if (Objects.isNull(environment)) {
            throw new BusinessException(ErrorCode.TASK_ENV_NOT_CONFIGURED,
                    CASE_ENV_MISSING_MESSAGE_PREFIX + caseId);
        }
        if (!EnableStatus.isEnabled(environment.status())) {
            throw new BusinessException(ErrorCode.TASK_ENV_DISABLED,
                    CASE_ENV_DISABLED_MESSAGE_PREFIX + caseId);
        }
        if (!StringUtils.isNotNull(environment.baseUrl())) {
            throw new BusinessException(ErrorCode.TASK_ENV_NOT_CONFIGURED,
                    CASE_ENV_BASE_URL_MISSING_MESSAGE_PREFIX + caseId);
        }
    }

    /**
     * 直接解析到节点的分配结果
     *
     * @param assignment      执行记录 ID 到节点 ID 的映射
     * @param nodeUnavailable 是否因无可用节点提前结束分配
     * @Author ByDWL
     */
    private record NodeSelection(Map<Long, Long> assignment, boolean nodeUnavailable) {
    }
}
