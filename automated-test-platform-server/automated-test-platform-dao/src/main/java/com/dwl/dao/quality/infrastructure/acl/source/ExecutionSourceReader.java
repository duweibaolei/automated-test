package com.dwl.dao.quality.infrastructure.acl.source;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.execution.mapper.execution.ExecutionStepResultMapper;
import com.dwl.dao.execution.mapper.execution.TaskExecutionMapper;
import com.dwl.dao.execution.mapper.task.TestTaskMapper;
import com.dwl.dao.test_management.mapper.testcase.TestCaseMapper;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.entity.ExecutionStepResult;
import com.dwl.model.domain.execution.support.ExecutionAttemptSupport;
import com.dwl.model.domain.quality.port.*;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.dwl.common.constant.execution.ExecutionConstant.FAILED_EXECUTION_STATUSES;

/**
 * 报告执行与用例数据源读取器
 * <p>
 * 读取执行记录、任务、用例与步骤结果，供报告数据源 ACL 组装最小快照。
 *
 * @Author ByDWL
 */
@Repository
@RequiredArgsConstructor
public class ExecutionSourceReader {

    /** 协作依赖：{@link TaskExecutionMapper} */
    private final TaskExecutionMapper taskExecutionMapper;
    /** 协作依赖：{@link TestTaskMapper} */
    private final TestTaskMapper testTaskMapper;
    /** 协作依赖：{@link TestCaseMapper} */
    private final TestCaseMapper testCaseMapper;
    /** 协作依赖：{@link ExecutionStepResultMapper} */
    private final ExecutionStepResultMapper executionStepResultMapper;

    /**
     * 查询任务下的执行记录快照
     *
     * @param taskId    任务 ID
     * @param attemptNo 执行次数
     * @return 执行记录快照列表
     */
    public List<TaskExecutionSnapshot> findTaskExecutions(Long taskId, Integer attemptNo) {
        if (Objects.isNull(taskId)) {
            return List.of();
        }
        return taskExecutionMapper.selectList(new LambdaQueryWrapper<TaskExecution>()
                        .eq(TaskExecution::getTaskId, taskId)
                        .eq(TaskExecution::getAttemptNo, Objects.isNull(attemptNo) ? 1 : attemptNo)
                        .orderByAsc(TaskExecution::getId))
                .stream()
                .map(execution -> new TaskExecutionSnapshot(
                        execution.getId(), execution.getCaseId(), execution.getStatus(),
                        execution.getRetryIndex()))
                .toList();
    }

    /**
     * 查询失败用例快照
     *
     * @param executionIds 执行记录 ID 集合
     * @return 失败用例快照列表
     */
    public List<FailedCaseSnapshot> findFailedCases(Collection<Long> executionIds) {
        if (Objects.isNull(executionIds) || executionIds.isEmpty()) {
            return List.of();
        }
        List<TaskExecution> executions = taskExecutionMapper.selectList(
                new LambdaQueryWrapper<TaskExecution>()
                        .in(TaskExecution::getId, executionIds)
                        .in(TaskExecution::getStatus, FAILED_EXECUTION_STATUSES)
                        .orderByAsc(TaskExecution::getId));
        if (executions.isEmpty()) {
            return List.of();
        }
        List<Long> caseIds = executions.stream().map(TaskExecution::getCaseId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, TestCase> caseMap = caseIds.isEmpty() ? Map.of()
                : testCaseMapper.selectList(new LambdaQueryWrapper<TestCase>()
                        .in(TestCase::getId, caseIds)).stream()
                .collect(Collectors.toMap(TestCase::getId, Function.identity(),
                        (existing, ignored) -> existing));

        return executions.stream().map(execution -> {
            TestCase testCase = caseMap.get(execution.getCaseId());
            return new FailedCaseSnapshot(execution.getId(), execution.getCaseId(),
                    Objects.isNull(testCase) ? null : testCase.getCaseNo(),
                    Objects.isNull(testCase) ? null : testCase.getCaseName(),
                    execution.getStatus(), execution.getRetryIndex(),
                    execution.getFailedStep(), execution.getErrorMessage(),
                    execution.getScreenshotUrl(), execution.getDurationMs(),
                    execution.getStartTime(), execution.getEndTime());
        }).toList();
    }

    /**
     * 查询任务名称
     *
     * @param taskIds 任务 ID 集合
     * @return 任务 ID 到名称的映射
     */
    public Map<Long, String> findTaskNames(Collection<Long> taskIds) {
        if (Objects.isNull(taskIds) || taskIds.isEmpty()) {
            return Map.of();
        }
        return testTaskMapper.selectList(new LambdaQueryWrapper<TestTask>()
                        .in(TestTask::getId, taskIds))
                .stream()
                .collect(Collectors.toMap(TestTask::getId, TestTask::getTaskName,
                        (existing, ignored) -> existing));
    }

    /**
     * 查询用例编号
     *
     * @param caseIds 用例 ID 集合
     * @return 用例 ID 到编号的映射
     */
    public Map<Long, String> findCaseNos(Collection<Long> caseIds) {
        if (Objects.isNull(caseIds) || caseIds.isEmpty()) {
            return Map.of();
        }
        return testCaseMapper.selectList(new LambdaQueryWrapper<TestCase>()
                        .in(TestCase::getId, caseIds))
                .stream()
                .collect(Collectors.toMap(TestCase::getId, TestCase::getCaseNo,
                        (existing, ignored) -> existing));
    }

    /**
     * 查询执行记录的分析上下文
     *
     * @param executionId 执行记录 ID
     * @return 分析上下文，执行记录不存在返回 null
     */
    public ExecutionAnalysisSnapshot findExecutionAnalysisContext(Long executionId) {
        if (Objects.isNull(executionId)) {
            return null;
        }
        TaskExecution execution = taskExecutionMapper.selectById(executionId);
        if (Objects.isNull(execution)) {
            return null;
        }
        String caseName = null;
        if (Objects.nonNull(execution.getCaseId())) {
            TestCase testCase = testCaseMapper.selectById(execution.getCaseId());
            caseName = Objects.isNull(testCase) ? null : testCase.getCaseName();
        }
        List<ExecutionStepResult> steps = executionStepResultMapper.selectList(
                new LambdaQueryWrapper<ExecutionStepResult>()
                        .eq(ExecutionStepResult::getExecutionId, executionId)
                        .orderByAsc(ExecutionStepResult::getStepOrder)
                        .last("LIMIT 50"));
        String executionLog = steps.stream()
                .map(this::formatStepLog)
                .collect(Collectors.joining("\n"));
        return new ExecutionAnalysisSnapshot(executionId, execution.getTaskId(), caseName,
                execution.getErrorMessage(), executionLog);
    }

    /**
     * 查询执行记录质量快照
     *
     * @param executionIds 执行记录 ID 集合
     * @return 执行质量快照列表
     */
    public List<ExecutionQualitySnapshot> findExecutionQuality(Collection<Long> executionIds) {
        if (Objects.isNull(executionIds) || executionIds.isEmpty()) {
            return List.of();
        }
        return taskExecutionMapper.selectList(new LambdaQueryWrapper<TaskExecution>()
                        .in(TaskExecution::getId, executionIds))
                .stream()
                .map(execution -> new ExecutionQualitySnapshot(execution.getId(), execution.getCaseId(),
                        execution.getStatus(), execution.getDurationMs()))
                .toList();
    }

    /**
     * 查询任务关联的变更分析 ID
     *
     * @param taskId 任务 ID
     * @return 变更分析 ID，未关联返回 null
     */
    public Long findTaskAnalysisId(Long taskId) {
        if (Objects.isNull(taskId)) {
            return null;
        }
        TestTask task = testTaskMapper.selectById(taskId);
        return Objects.isNull(task) ? null : task.getAnalysisId();
    }

    /**
     * 查询变更分析下全部任务的执行质量快照
     *
     * @param analysisId 变更分析 ID
     * @return 执行质量快照列表
     */
    public List<ExecutionQualitySnapshot> findAnalysisExecutions(Long analysisId) {
        if (Objects.isNull(analysisId)) {
            return List.of();
        }
        List<TestTask> tasks = testTaskMapper.selectList(new LambdaQueryWrapper<TestTask>()
                .eq(TestTask::getAnalysisId, analysisId));
        if (tasks.isEmpty()) {
            return List.of();
        }
        // 同一任务重跑会产生多轮执行记录，只统计当前执行次数，避免历史轮次重复计入质量分析
        Map<Long, Integer> taskAttempts = new HashMap<>();
        for (TestTask task : tasks) {
            if (Objects.nonNull(task.getId())) {
                taskAttempts.put(task.getId(), ExecutionAttemptSupport.attemptOf(task));
            }
        }
        return taskExecutionMapper.selectList(new LambdaQueryWrapper<TaskExecution>()
                        .in(TaskExecution::getTaskId, taskAttempts.keySet()))
                .stream()
                .filter(execution -> Objects.equals(execution.getAttemptNo(),
                        taskAttempts.get(execution.getTaskId())))
                .map(execution -> new ExecutionQualitySnapshot(execution.getId(), execution.getCaseId(),
                        execution.getStatus(), execution.getDurationMs()))
                .toList();
    }

    /**
     * 查询用例简要信息
     *
     * @param caseIds 用例 ID 集合
     * @return 用例简要快照列表
     */
    public List<CaseBriefSnapshot> findCaseBriefs(Collection<Long> caseIds) {
        if (Objects.isNull(caseIds) || caseIds.isEmpty()) {
            return List.of();
        }
        return testCaseMapper.selectList(new LambdaQueryWrapper<TestCase>()
                        .in(TestCase::getId, caseIds))
                .stream()
                .map(testCase -> new CaseBriefSnapshot(testCase.getId(), testCase.getCaseNo(),
                        testCase.getCaseName()))
                .toList();
    }

    /**
     * 格式化单步执行日志
     *
     * @param step 步骤结果
     * @return 日志行
     */
    private String formatStepLog(ExecutionStepResult step) {
        StringBuilder line = new StringBuilder("step ").append(step.getStepOrder())
                .append(' ').append(Objects.isNull(step.getActionType()) ? "-" : step.getActionType());
        if (Objects.nonNull(step.getAssertType())) {
            line.append(" assert=").append(step.getAssertType());
        }
        if (Objects.nonNull(step.getActualValue())) {
            line.append(" actual=").append(step.getActualValue());
        }
        if (Objects.nonNull(step.getErrorMessage())) {
            line.append(" error=").append(step.getErrorMessage());
        }
        return line.toString();
    }
}