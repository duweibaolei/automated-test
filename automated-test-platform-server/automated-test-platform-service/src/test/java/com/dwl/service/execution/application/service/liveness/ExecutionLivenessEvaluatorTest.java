package com.dwl.service.execution.application.service.liveness;

import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.model.domain.execution.aggregate.ExecNode;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.repository.ExecNodeRepository;
import com.dwl.service.execution.config.ExecutionProperties;
import com.dwl.service.execution.config.ExecutionRecoveryProperties;
import com.dwl.service.execution.infrastructure.cache.ExecNodeRuntimeCache;
import com.dwl.service.execution.infrastructure.cache.ExecutionActivityCache;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/**
 * 执行记录存活判定测试
 * <p>
 * 覆盖活跃标记判活、节点繁忙按硬超时延长、节点离线或空闲判死，确保正常长任务不被误回收
 *
 * @Author ByDWL
 */
@ExtendWith(MockitoExtension.class)
class ExecutionLivenessEvaluatorTest {

    private static final Long EXECUTION_ID = 100L;
    private static final Long NODE_ID = 9L;
    private static final long HEARTBEAT_TIMEOUT_SECONDS = 90L;
    private static final long HARD_TIMEOUT_SECONDS = 7200L;

    @Mock
    private ExecutionActivityCache executionActivityCache;

    @Mock
    private ExecNodeRepository execNodeRepository;

    @Mock
    private ExecNodeRuntimeCache execNodeRuntimeCache;

    private ExecutionLivenessEvaluator evaluator;

    private LocalDateTime now;

    /**
     * 构造判定器与当前时间
     */
    @BeforeEach
    void setUp() {
        ExecutionProperties executionProperties = new ExecutionProperties();
        executionProperties.setNodeHeartbeatTimeoutSeconds(HEARTBEAT_TIMEOUT_SECONDS);
        ExecutionRecoveryProperties recoveryProperties = new ExecutionRecoveryProperties();
        recoveryProperties.setHardTimeoutSeconds(HARD_TIMEOUT_SECONDS);
        evaluator = new ExecutionLivenessEvaluator(executionActivityCache, execNodeRepository,
                execNodeRuntimeCache, executionProperties, recoveryProperties);
        now = LocalDateTime.of(2026, 12, 18, 12, 0);
    }

    /**
     * 阈值内收到过执行日志应直接判活，不再依赖节点状态
     */
    @Test
    void shouldBeAliveWhenActivityMarkerPresent() {
        when(executionActivityCache.isActive(EXECUTION_ID)).thenReturn(true);

        boolean alive = evaluator.isAlive(execution(now.minusSeconds(3600)), now);

        assertThat(alive).isTrue();
        verify(execNodeRepository, never()).findById(NODE_ID);
    }

    /**
     * 节点健康且仍有在飞任务时，未超过硬超时的记录应判活
     */
    @Test
    void shouldBeAliveWhenNodeBusyWithinHardTimeout() {
        when(execNodeRepository.findById(NODE_ID))
                .thenReturn(node(now.minusSeconds(10)));
        when(execNodeRuntimeCache.find("node-a"))
                .thenReturn(Optional.of(new ExecNodeRuntimeCache.NodeRuntime(1, 4, "chromium")));

        boolean alive = evaluator.isAlive(execution(now.minusSeconds(600)), now);

        assertThat(alive).isTrue();
    }

    /**
     * 节点繁忙但已超过硬超时上限时应判死并允许回收
     */
    @Test
    void shouldBeDeadWhenNodeBusyBeyondHardTimeout() {
        when(execNodeRepository.findById(NODE_ID))
                .thenReturn(node(now.minusSeconds(10)));
        when(execNodeRuntimeCache.find("node-a"))
                .thenReturn(Optional.of(new ExecNodeRuntimeCache.NodeRuntime(1, 4, "chromium")));

        boolean alive = evaluator.isAlive(execution(now.minusSeconds(HARD_TIMEOUT_SECONDS + 60)), now);

        assertThat(alive).isFalse();
    }

    /**
     * 节点心跳过期视为离线，不再按繁忙延长存活
     */
    @Test
    void shouldBeDeadWhenNodeHeartbeatExpired() {
        when(execNodeRepository.findById(NODE_ID))
                .thenReturn(node(now.minusSeconds(HEARTBEAT_TIMEOUT_SECONDS + 30)));

        boolean alive = evaluator.isAlive(execution(now.minusSeconds(600)), now);

        assertThat(alive).isFalse();
        verify(execNodeRuntimeCache, never()).find("node-a");
    }

    /**
     * 节点繁忙但执行记录没有任何活动时间时无法证明存活，应判死
     */
    @Test
    void shouldBeDeadWhenNodeBusyButNoActivity() {
        when(execNodeRepository.findById(NODE_ID))
                .thenReturn(node(now.minusSeconds(10)));
        when(execNodeRuntimeCache.find("node-a"))
                .thenReturn(Optional.of(new ExecNodeRuntimeCache.NodeRuntime(1, 4, "chromium")));

        boolean alive = evaluator.isAlive(execution(null), now);

        assertThat(alive).isFalse();
    }

    /**
     * 执行记录未分配节点时不存在节点存活信号，应判死
     */
    @Test
    void shouldBeDeadWhenNodeMissing() {
        TaskExecution execution = execution(now.minusSeconds(600));
        execution.setNodeId(null);

        boolean alive = evaluator.isAlive(execution, now);

        assertThat(alive).isFalse();
        verifyNoInteractions(execNodeRepository);
    }

    /**
     * 构造执行记录
     *
     * @param activityTime 最近活动时间，可为空
     * @return 执行记录
     */
    private TaskExecution execution(LocalDateTime activityTime) {
        return TaskExecution.builder()
                .id(EXECUTION_ID)
                .taskId(1L)
                .caseId(10L)
                .nodeId(NODE_ID)
                .attemptNo(1)
                .retryIndex(0)
                .status(ExecutionTaskStatus.RUNNING.getCode())
                .updatedAt(activityTime)
                .startTime(activityTime)
                .build();
    }

    /**
     * 构造执行节点
     *
     * @param lastHeartbeat 最近心跳时间
     * @return 执行节点
     */
    private ExecNode node(LocalDateTime lastHeartbeat) {
        return ExecNode.builder()
                .id(NODE_ID)
                .nodeName("node-a")
                .lastHeartbeat(lastHeartbeat)
                .build();
    }
}
