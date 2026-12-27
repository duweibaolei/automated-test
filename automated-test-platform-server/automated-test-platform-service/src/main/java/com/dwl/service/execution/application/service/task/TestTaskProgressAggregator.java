package com.dwl.service.execution.application.service.task;

import com.dwl.common.ddd.DomainEventPublisher;
import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.event.TaskCompletedEvent;
import com.dwl.model.domain.execution.repository.TaskExecutionRepository;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.model.domain.execution.support.ExecutionAttemptSupport;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 测试任务进度聚合器
 * <p>
 * 按任务当前执行次数下的执行记录重算进度与计数；同一用例的重试只取最终一条记录参与统计，
 * 全部终态时任务置 completed 或 failed 并发布 TaskCompletedEvent。未结束时返回剩余可派发额度，
 * 供结果受理与恢复动作继续派发。任务非 running (含 paused) 时不聚合，返回 0 额度；
 * 迟到真实结果到达时允许先重新打开终态任务再按真实记录重算
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        测试任务进度聚合器
        
        按任务当前执行次数下的执行记录重算进度与计数；同一用例的重试只取最终一条记录参与统计，全部终态时任务置 completed 或 failed 并发布 TaskCompletedEvent。未结束时返回剩余可派发额度，供结果受理与恢复动作继续派发。任务非 running (含 paused) 时不聚合，返回 0 额度；迟到真实结果到达时允许先重新打开终态任务再按真实记录重算
        """)
public class TestTaskProgressAggregator {

    /** 协作依赖：{@link TaskExecutionRepository} */
    private final TaskExecutionRepository taskExecutionRepository;
    /** 协作依赖：{@link TestTaskRepository} */
    private final TestTaskRepository testTaskRepository;
    /** 协作依赖：{@link DomainEventPublisher} */
    private final DomainEventPublisher domainEventPublisher;

    /**
     * 重算任务进度并返回剩余派发额度
     *
     * @param taskId 任务 ID
     * @return 剩余可派发条数；任务未运行或已结束时为 0
     */
    @Transactional(rollbackFor = Exception.class)
    public int aggregate(Long taskId) {
        return doAggregate(taskId, null, false);
    }

    /**
     * 迟到真实结果落库后重算任务进度
     * <p>
     * 任务可能已被超时回收收敛为终态，且执行记录属于任务当前执行次数时，
     * 先重新打开再按真实执行记录重新判定；历史执行次数的迟到结果不影响当前轮次结论
     *
     * @param taskId    任务 ID
     * @param attemptNo 迟到结果所属执行次数
     * @return 剩余可派发条数
     */
    @Transactional(rollbackFor = Exception.class)
    public int aggregateAfterLateResult(Long taskId, Integer attemptNo) {
        return doAggregate(taskId, attemptNo, true);
    }

    /**
     * 重算任务进度
     *
     * @param taskId         任务 ID
     * @param lateAttemptNo  迟到结果所属执行次数，普通聚合为空
     * @param reopenTerminal 是否允许重新打开终态任务
     * @return 剩余可派发条数
     */
    private int doAggregate(Long taskId, Integer lateAttemptNo, boolean reopenTerminal) {
        TestTask testTask = testTaskRepository.findById(taskId);
        if (Objects.isNull(testTask)) {
            log.warn("跳过任务进度聚合，任务不存在：taskId={}", taskId);
            return 0;
        }
        boolean sameAttempt = Objects.equals(lateAttemptNo, testTask.getAttemptNo());
        if (reopenTerminal && sameAttempt && isTerminal(testTask.getStatus())) {
            String originalStatus = testTask.getStatus();
            testTask.reopenForLateResult();
            log.info("迟到结果到达，重新打开终态任务：taskId={}，原状态={}，新状态={}",
                    taskId, originalStatus, testTask.getStatus());
        }
        if (!ExecutionTaskStatus.RUNNING.getCode().equals(testTask.getStatus())) {
            log.info("跳过任务进度聚合，任务未运行：taskId={}，status={}",
                    taskId, testTask.getStatus());
            return 0;
        }
        // 只统计当前执行次数，重跑前的历史执行记录不参与进度与结果判定
        List<TaskExecution> executions = loadLatestExecutions(taskId, testTask);
        int total = executions.size();
        if (total == 0) {
            return 0;
        }
        testTask.syncCaseTotal(total);
        ExecutionStatusCounts counts = countStatuses(executions);
        int terminalCount = counts.pass() + counts.fail() + counts.skip();
        if (terminalCount < total) {
            int progress = terminalCount * 100 / total;
            int currentProgress = Objects.isNull(testTask.getProgress()) ? 0 : testTask.getProgress();
            if (progress > currentProgress) {
                testTask.updateProgress(progress);
            }
            testTaskRepository.save(testTask);
            int concurrency = Objects.isNull(testTask.getConcurrency()) ? 1 : testTask.getConcurrency();
            return Math.max(0, concurrency - counts.running());
        }

        if (counts.fail() > 0) {
            testTask.fail(counts.pass(), counts.fail(), counts.skip(), resolveFailureReason(executions));
        } else {
            testTask.complete(counts.pass(), counts.fail(), counts.skip());
        }
        testTaskRepository.save(testTask);
        domainEventPublisher.publish(new TaskCompletedEvent(testTask));
        log.info("测试任务已结束：id={}，taskNo={}，status={}，pass={}，fail={}，skip={}",
                testTask.getId(), testTask.getTaskNo(), testTask.getStatus(),
                counts.pass(), counts.fail(), counts.skip());
        return 0;
    }

    /**
     * 加载当前执行次数下每个用例的最新执行记录
     *
     * @param taskId   任务 ID
     * @param testTask 任务聚合根
     * @return 每个用例的最新执行记录
     */
    private List<TaskExecution> loadLatestExecutions(Long taskId, TestTask testTask) {
        return ExecutionAttemptSupport.latestPerCase(
                taskExecutionRepository.findByTaskIdAndAttemptNo(taskId,
                        ExecutionAttemptSupport.attemptOf(testTask)),
                execution -> Objects.isNull(execution.getCaseId())
                        ? execution.getId() : execution.getCaseId(),
                execution -> ExecutionAttemptSupport.retryIndexOf(execution.getRetryIndex()));
    }

    /**
     * 统计各状态的执行记录数量
     *
     * @param executions 执行记录列表
     * @return 状态计数
     */
    private ExecutionStatusCounts countStatuses(List<TaskExecution> executions) {
        int passCount = 0;
        int failCount = 0;
        int skipCount = 0;
        int runningCount = 0;
        for (TaskExecution execution : executions) {
            String status = execution.getStatus();
            if (ExecutionTaskStatus.PASSED.getCode().equals(status)) {
                passCount++;
            } else if (ExecutionTaskStatus.FAILED.getCode().equals(status)
                    || ExecutionTaskStatus.ERROR.getCode().equals(status)) {
                failCount++;
            } else if (ExecutionTaskStatus.SKIPPED.getCode().equals(status)) {
                skipCount++;
            } else if (ExecutionTaskStatus.RUNNING.getCode().equals(status)) {
                runningCount++;
            }
        }
        return new ExecutionStatusCounts(passCount, failCount, skipCount, runningCount);
    }

    /**
     * 执行状态计数
     *
     * @param pass    通过数
     * @param fail    失败数
     * @param skip    跳过数
     * @param running 运行中数
     */
    private record ExecutionStatusCounts(int pass, int fail, int skip, int running) {
    }

    /**
     * 判断任务是否处于终态
     *
     * @param status 任务状态
     * @return completed 或 failed 返回 true
     */
    private boolean isTerminal(String status) {
        return ExecutionTaskStatus.COMPLETED.getCode().equals(status)
                || ExecutionTaskStatus.FAILED.getCode().equals(status);
    }

    /**
     * 解析任务级失败原因
     * <p>
     * 取第一条失败或错误执行记录的错误信息，均无时给出通用原因
     *
     * @param executions 执行记录列表
     * @return 失败原因
     */
    private String resolveFailureReason(List<TaskExecution> executions) {
        return executions.stream()
                .filter(execution -> ExecutionTaskStatus.FAILED.getCode().equals(execution.getStatus())
                        || ExecutionTaskStatus.ERROR.getCode().equals(execution.getStatus()))
                .map(TaskExecution::getErrorMessage)
                .filter(message -> Objects.nonNull(message) && !message.isBlank())
                .findFirst()
                .orElse("存在失败的执行记录");
    }
}
