package com.dwl.service.execution.application.handler.execution.recovery;

import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.repository.TaskExecutionRepository;
import com.dwl.service.execution.application.service.dispatch.TaskExecutionDispatcher;
import com.dwl.service.execution.application.service.liveness.ExecutionLivenessEvaluator;
import com.dwl.service.execution.application.service.task.TestTaskProgressAggregator;
import com.dwl.service.execution.config.ExecutionProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static com.dwl.common.constant.execution.ExecutionConstant.TIMEOUT_RECOVERY_ERROR_MESSAGE;

/**
 * 执行记录超时回收扫描器
 * <p>
 * 周期扫描「任务运行中 + 当前执行轮次 running 记录超过阈值」的执行记录并置为 error：
 * 结果或指令消息丢失、消费者停机超过消息存活时间、节点离线后，记录会永久停在 running，
 * 进度不收敛、报告不生成，本扫描器负责兜底回收。回收前由存活判定器结合执行日志活跃标记、
 * 节点心跳与在飞任务数确认记录确实失活，正常长任务不会被固定阈值误回收；
 * 回收使用状态条件更新，与补派发互斥；回收后由进度聚合器重算任务进度，
 * 必要时继续派发剩余待执行记录。迟到真实结果可覆盖本次回收写入的错误并重新收敛任务
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@Schema(description = """
        执行记录超时回收扫描器
        
        周期扫描「任务运行中 + 当前执行轮次 running 记录超过阈值」的执行记录并置为 error：结果或指令消息丢失、消费者停机超过消息存活时间、节点离线后，记录会永久停在 running，进度不收敛、报告不生成，本扫描器负责兜底回收。回收前由存活判定器结合执行日志活跃标记、节点心跳与在飞任务数确认记录确实失活，正常长任务不会被固定阈值误回收；回收使用状态条件更新，与补派发互斥；回收后由进度聚合器重算任务进度，必要时继续派发剩余待执行记录。迟到真实结果可覆盖本次回收写入的错误并重新收敛任务
        """)
public class ExecutionTimeoutRecoveryScanner {

    private final TaskExecutionRepository taskExecutionRepository;
    private final TestTaskProgressAggregator testTaskProgressAggregator;
    private final TaskExecutionDispatcher taskExecutionDispatcher;
    private final ExecutionLivenessEvaluator executionLivenessEvaluator;

    /**
     * running 记录判定超时的秒数
     */
    private final long runningTimeoutSeconds;

    /**
     * 单轮最多扫描的执行记录数
     */
    private final int batchSize;

    /**
     * 构造函数
     *
     * @param taskExecutionRepository    执行记录仓储
     * @param testTaskProgressAggregator 任务进度聚合器
     * @param taskExecutionDispatcher    执行指令派发器
     * @param executionLivenessEvaluator 执行记录存活判定器
     * @param executionProperties        执行管控配置
     */
    public ExecutionTimeoutRecoveryScanner(TaskExecutionRepository taskExecutionRepository,
                                           TestTaskProgressAggregator testTaskProgressAggregator,
                                           TaskExecutionDispatcher taskExecutionDispatcher,
                                           ExecutionLivenessEvaluator executionLivenessEvaluator,
                                           ExecutionProperties executionProperties) {
        this.taskExecutionRepository = taskExecutionRepository;
        this.testTaskProgressAggregator = testTaskProgressAggregator;
        this.taskExecutionDispatcher = taskExecutionDispatcher;
        this.executionLivenessEvaluator = executionLivenessEvaluator;
        this.runningTimeoutSeconds = executionProperties.getRunningTimeoutSeconds();
        this.batchSize = executionProperties.getRunningRecoveryBatchSize();
    }

    /**
     * 定时扫描并回收超时的运行中执行记录
     */
    @Scheduled(fixedDelayString = "${atp.execution.running-recovery-interval-ms:60000}")
    public void scan() {
        scanAt(LocalDateTime.now());
    }

    /**
     * 在指定时间点执行一次回收扫描
     *
     * @param now 当前时间
     * @return 实际回收的执行记录数
     */
    public int scanAt(LocalDateTime now) {
        LocalDateTime threshold = now.minusSeconds(runningTimeoutSeconds);
        List<TaskExecution> timedOut = taskExecutionRepository
                .findTimeoutRunningExecutions(threshold, batchSize);
        if (timedOut.isEmpty()) {
            return 0;
        }
        Set<Long> affectedTaskIds = new LinkedHashSet<>();
        int recovered = 0;
        for (TaskExecution execution : timedOut) {
            if (Objects.isNull(execution) || Objects.isNull(execution.getId())) {
                continue;
            }
            try {
                if (executionLivenessEvaluator.isAlive(execution, now)) {
                    log.debug("执行记录仍有存活信号，跳过回收：executionId={}", execution.getId());
                    continue;
                }
                if (!taskExecutionRepository.recoverTimeoutExecution(
                        execution.getId(), threshold, now, TIMEOUT_RECOVERY_ERROR_MESSAGE)) {
                    continue;
                }
                recovered++;
                if (Objects.nonNull(execution.getTaskId())) {
                    affectedTaskIds.add(execution.getTaskId());
                }
            } catch (Exception e) {
                log.warn("执行记录超时回收失败，已跳过：executionId={}", execution.getId(), e);
            }
        }
        convergeTaskProgress(affectedTaskIds);
        if (recovered > 0) {
            log.warn("超时执行记录已回收：count={}，tasks={}，thresholdSeconds={}",
                    recovered, affectedTaskIds.size(), runningTimeoutSeconds);
        }
        return recovered;
    }

    /**
     * 回收后重算任务进度并按剩余额度补派发
     *
     * @param taskIds 受影响的运行中任务 ID
     */
    private void convergeTaskProgress(Set<Long> taskIds) {
        for (Long taskId : taskIds) {
            try {
                int remainingSlots = testTaskProgressAggregator.aggregate(taskId);
                if (remainingSlots > 0) {
                    taskExecutionDispatcher.dispatchPending(taskId, remainingSlots);
                }
            } catch (Exception e) {
                log.warn("超时回收后任务进度收敛失败，已跳过：taskId={}", taskId, e);
            }
        }
    }
}
