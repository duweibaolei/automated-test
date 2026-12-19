package com.dwl.service.execution.application.handler.execution.recovery;

import com.dwl.model.domain.execution.repository.TaskExecutionRepository;
import com.dwl.service.execution.application.service.dispatch.TaskExecutionDispatcher;
import com.dwl.service.execution.application.service.task.TestTaskProgressAggregator;
import com.dwl.service.execution.config.ExecutionProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 执行记录补派发扫描器
 * <p>
 * 周期扫描「任务运行中 + 当前执行轮次仍有超时 pending 记录」的任务，先由进度聚合器取回剩余额度，
 * 再走既有派发流程补派发。无可用节点时派发器保留 pending 并告警，下一轮继续重试；
 * 不改动任何终态，也不新增状态
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@Schema(description = """
        执行记录补派发扫描器
        
        周期扫描「任务运行中 + 当前执行轮次仍有超时 pending 记录」的任务，先由进度聚合器取回剩余额度，再走既有派发流程补派发。无可用节点时派发器保留 pending 并告警，下一轮继续重试；不改动任何终态，也不新增状态
        """)
public class ExecutionRedispatchScanner {

    private final TaskExecutionRepository taskExecutionRepository;
    private final TestTaskProgressAggregator testTaskProgressAggregator;
    private final TaskExecutionDispatcher taskExecutionDispatcher;

    /**
     * pending 记录超时秒数，超过才纳入补派发
     */
    private final long pendingTimeoutSeconds;

    /**
     * 单轮最多扫描的任务数
     */
    private final int batchSize;

    /**
     * 构造函数
     *
     * @param taskExecutionRepository    执行记录仓储
     * @param testTaskProgressAggregator 任务进度聚合器
     * @param taskExecutionDispatcher    执行指令派发器
     * @param executionProperties        执行管控配置
     */
    public ExecutionRedispatchScanner(TaskExecutionRepository taskExecutionRepository,
                                      TestTaskProgressAggregator testTaskProgressAggregator,
                                      TaskExecutionDispatcher taskExecutionDispatcher,
                                      ExecutionProperties executionProperties) {
        this.taskExecutionRepository = taskExecutionRepository;
        this.testTaskProgressAggregator = testTaskProgressAggregator;
        this.taskExecutionDispatcher = taskExecutionDispatcher;
        this.pendingTimeoutSeconds = executionProperties.getRedispatchPendingSeconds();
        this.batchSize = executionProperties.getRedispatchBatchSize();
    }

    /**
     * 定时扫描并补派发
     */
    @Scheduled(fixedDelayString = "${atp.execution.redispatch-scan-interval-ms:30000}")
    public void scan() {
        scanAt(LocalDateTime.now());
    }

    /**
     * 在指定时间点执行一次扫描
     *
     * @param now 当前时间
     */
    public void scanAt(LocalDateTime now) {
        List<Long> taskIds = taskExecutionRepository.findRedispatchTaskIds(
                now.minusSeconds(pendingTimeoutSeconds), batchSize);
        int dispatched = 0;
        for (Long taskId : taskIds) {
            try {
                int remainingSlots = testTaskProgressAggregator.aggregate(taskId);
                if (remainingSlots <= 0) {
                    continue;
                }
                dispatched += taskExecutionDispatcher.dispatchPending(taskId, remainingSlots);
            } catch (Exception e) {
                log.warn("重派发扫描已跳过单个任务：taskId={}", taskId, e);
            }
        }
        if (dispatched > 0) {
            log.info("待执行记录已重新派发：tasks={}，count={}", taskIds.size(), dispatched);
        }
    }
}
