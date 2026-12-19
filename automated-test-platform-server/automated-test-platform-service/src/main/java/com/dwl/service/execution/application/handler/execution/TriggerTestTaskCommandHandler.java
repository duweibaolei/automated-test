package com.dwl.service.execution.application.handler.execution;

import com.dwl.common.enums.EnableStatus;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.quality.infrastructure.acl.source.ExecutionAttemptSupport;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.entity.TaskCaseRelation;
import com.dwl.model.domain.execution.port.context.CaseExecutionContext;
import com.dwl.model.domain.execution.port.context.EnvironmentContext;
import com.dwl.model.domain.execution.port.context.ExecutableCase;
import com.dwl.model.domain.execution.port.environment.ExecutionEnvironmentPort;
import com.dwl.model.domain.execution.port.testcase.ExecutableCasePort;
import com.dwl.model.domain.execution.repository.TaskExecutionRepository;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.service.execution.application.command.lifecycle.TriggerTestTaskCommand;
import com.dwl.service.execution.application.service.dispatch.TaskExecutionDispatcher;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.dwl.common.constant.execution.ExecutionConstant.*;

/**
 * 触发测试任务命令处理器
 * <p>
 * 流程：加载任务与用例 -> 校验 pending -> 校验用例可执行 -> 解析环境上下文
 * -> 生成待执行记录 -> 任务置 running -> 按并发额度派发首批执行指令。
 * 仅 pending 可触发，条件更新影响 0 行返回 3003；环境缺失/禁用/baseUrl 为空返回 3008/3009；
 * 派发失败抛出异常使整个触发回滚，任务保持 pending；剩余记录在结果回传后由聚合器补派发
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        触发测试任务命令处理器
        
        流程：加载任务与用例 -> 校验 pending -> 校验用例可执行 -> 解析环境上下文-> 生成待执行记录 -> 任务置 running -> 按并发额度派发首批执行指令。仅 pending 可触发，条件更新影响 0 行返回 3003；环境缺失/禁用/baseUrl 为空返回 3008/3009；派发失败抛出异常使整个触发回滚，任务保持 pending；剩余记录在结果回传后由聚合器补派发
        """)
public class TriggerTestTaskCommandHandler {

    private final TestTaskRepository testTaskRepository;
    private final TaskExecutionRepository taskExecutionRepository;
    private final ExecutableCasePort executableCasePort;
    private final ExecutionEnvironmentPort executionEnvironmentPort;
    private final TaskExecutionDispatcher taskExecutionDispatcher;

    /**
     * 处理触发测试任务命令
     *
     * @param command 触发测试任务命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(TriggerTestTaskCommand command) {
        TestTask testTask = testTaskRepository.findWithCaseRelationsById(command.getTaskId());
        if (Objects.isNull(testTask)) {
            throw new BusinessException(ErrorCode.TASK_NOT_FOUND);
        }
        if (!ExecutionTaskStatus.PENDING.getCode().equals(testTask.getStatus())) {
            throw new BusinessException(ErrorCode.TASK_STATUS_NOT_ALLOWED,
                    "任务当前状态不允许触发执行：" + testTask.getStatus());
        }

        List<Long> allCaseIds = testTask.getCaseRelations().stream()
                .map(TaskCaseRelation::getCaseId)
                .distinct()
                .toList();
        // 重跑失败用例时只触发指定子集，子集必须来自任务关联用例
        List<Long> caseIds = Objects.isNull(command.getCaseIds())
                ? allCaseIds
                : command.getCaseIds().stream().filter(allCaseIds::contains).distinct().toList();
        if (caseIds.isEmpty()) {
            throw new BusinessException(ErrorCode.TASK_CASE_EMPTY);
        }

        List<ExecutableCase> executableCases = executableCasePort.findByIds(caseIds);
        Map<Long, ExecutableCase> caseMap = executableCases.stream()
                .collect(Collectors.toMap(ExecutableCase::caseId, Function.identity(),
                        (existing, ignored) -> existing));
        List<Long> missingIds = caseIds.stream().filter(caseId -> !caseMap.containsKey(caseId)).toList();
        if (!missingIds.isEmpty()) {
            throw new BusinessException(ErrorCode.TASK_CASE_INVALID,
                    TASK_CASE_MISSING_MESSAGE_PREFIX + missingIds);
        }

        // 1. 逐用例解析环境，任务环境优先，为空时回退用例环境
        Map<Long, CaseExecutionContext> caseContexts = executionEnvironmentPort.findCaseContexts(caseIds);
        Map<Long, EnvironmentContext> environmentCache = new HashMap<>();
        for (Long caseId : caseIds) {
            CaseExecutionContext caseContext = caseContexts.get(caseId);
            Long envId = resolveEnvId(testTask, caseContext);
            EnvironmentContext environment = environmentCache.computeIfAbsent(envId,
                    id -> executionEnvironmentPort.findEnvironment(id).orElse(null));
            validateEnvironment(caseId, environment);
        }

        // 2. 创建待执行记录并推进任务状态
        List<TaskExecution> executions = new ArrayList<>(caseIds.size());
        int attemptNo = ExecutionAttemptSupport.attemptOf(testTask);
        for (Long caseId : caseIds) {
            TaskExecution execution = TaskExecution.create(testTask.getId(), caseId, null, 0);
            execution.setAttemptNo(attemptNo);
            executions.add(execution);
        }
        taskExecutionRepository.saveAll(executions);

        testTask.syncCaseTotal(caseIds.size());
        testTask.start();
        boolean updated = testTaskRepository.updateStatusIfCurrent(testTask,
                Set.of(ExecutionTaskStatus.PENDING.getCode()));
        if (!updated) {
            throw new BusinessException(ErrorCode.TASK_STATUS_NOT_ALLOWED,
                    TASK_STATUS_CONFLICT_MESSAGE);
        }

        // 3. 按任务并发额度派发首批执行指令，剩余记录由结果回传后的聚合器补派发；
        // 无可用节点时直接拒绝并回滚，任务保持 pending
        int concurrency = Objects.isNull(testTask.getConcurrency()) ? 1 : testTask.getConcurrency();
        int dispatched = taskExecutionDispatcher.dispatchPending(testTask, concurrency, true);
        log.info("测试任务已触发：id={}，taskNo={}，executions={}，dispatched={}",
                testTask.getId(), testTask.getTaskNo(), executions.size(), dispatched);
    }

    /**
     * 解析用例生效的环境 ID
     *
     * @param testTask    测试任务
     * @param caseContext 用例上下文，可为 null
     * @return 环境 ID
     */
    private Long resolveEnvId(TestTask testTask, CaseExecutionContext caseContext) {
        if (Objects.nonNull(testTask.getEnvId())) {
            return testTask.getEnvId();
        }
        Long caseEnvId = Objects.isNull(caseContext) ? null : caseContext.envId();
        if (Objects.isNull(caseEnvId)) {
            throw new BusinessException(ErrorCode.TASK_ENV_NOT_CONFIGURED,
                    TASK_ENV_NOT_CONFIGURED_MESSAGE);
        }
        return caseEnvId;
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
}
