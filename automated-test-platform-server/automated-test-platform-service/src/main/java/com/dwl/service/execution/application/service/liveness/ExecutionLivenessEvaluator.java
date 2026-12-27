package com.dwl.service.execution.application.service.liveness;

import com.dwl.model.domain.execution.aggregate.ExecNode;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.repository.ExecNodeRepository;
import com.dwl.service.execution.config.ExecutionProperties;
import com.dwl.service.execution.config.ExecutionRecoveryProperties;
import com.dwl.service.execution.infrastructure.cache.ExecNodeRuntimeCache;
import com.dwl.service.execution.infrastructure.cache.ExecutionActivityCache;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 执行记录存活判定器
 * <p>
 * 超时回收前判断执行记录是否仍可能存活，避免长任务被固定阈值误回收：
 * 1. 阈值内收到过执行过程日志 (活跃标记) 直接判活；
 * 2. 节点心跳过期视为节点已离线，不再延长；
 * 3. 节点健康且仍有在飞任务时，按更长的硬超时上限判活，覆盖无日志的静默长步骤；
 * 4. 节点健康但无在飞任务时，本次执行已不在节点运行，按基础阈值回收
 *
 * @Author ByDWL
 */
@Component
@Schema(description = """
        执行记录存活判定器
        
        超时回收前判断执行记录是否仍可能存活，避免长任务被固定阈值误回收：阈值内收到过执行过程日志 (活跃标记) 直接判活；节点心跳过期视为节点已离线，不再延长；节点健康且仍有在飞任务时，按更长的硬超时上限判活，覆盖无日志的静默长步骤；节点健康但无在飞任务时，本次执行已不在节点运行，按基础阈值回收
        """)
public class ExecutionLivenessEvaluator {

    /** 协作依赖：{@link ExecutionActivityCache} */
    private final ExecutionActivityCache executionActivityCache;
    /** 协作依赖：{@link ExecNodeRepository} */
    private final ExecNodeRepository execNodeRepository;
    /** 协作依赖：{@link ExecNodeRuntimeCache} */
    private final ExecNodeRuntimeCache execNodeRuntimeCache;

    /**
     * 节点心跳有效期秒数
     */
    private final long heartbeatTimeoutSeconds;

    /**
     * 节点繁忙时的硬超时秒数
     */
    private final long hardTimeoutSeconds;

    /**
     * 构造函数
     *
     * @param executionActivityCache 执行活跃标记缓存
     * @param execNodeRepository     执行节点仓储
     * @param execNodeRuntimeCache   节点运行态缓存
     * @param executionProperties    执行管控配置
     * @param recoveryProperties     超时回收配置
     */
    public ExecutionLivenessEvaluator(ExecutionActivityCache executionActivityCache,
                                      ExecNodeRepository execNodeRepository,
                                      ExecNodeRuntimeCache execNodeRuntimeCache,
                                      ExecutionProperties executionProperties,
                                      ExecutionRecoveryProperties recoveryProperties) {
        this.executionActivityCache = executionActivityCache;
        this.execNodeRepository = execNodeRepository;
        this.execNodeRuntimeCache = execNodeRuntimeCache;
        this.heartbeatTimeoutSeconds = executionProperties.getNodeHeartbeatTimeoutSeconds();
        this.hardTimeoutSeconds = recoveryProperties.getHardTimeoutSeconds();
    }

    /**
     * 判断执行记录是否仍可能存活
     *
     * @param execution 执行记录
     * @param now       当前时间
     * @return 仍可能存活返回 true，扫描应跳过回收
     */
    public boolean isAlive(TaskExecution execution, LocalDateTime now) {
        if (Objects.isNull(execution)) {
            return false;
        }
        if (executionActivityCache.isActive(execution.getId())) {
            return true;
        }
        if (!isNodeBusy(execution.getNodeId(), now)) {
            return false;
        }
        LocalDateTime lastActivity = lastActivity(execution);
        if (Objects.isNull(lastActivity)) {
            return false;
        }
        return lastActivity.isAfter(now.minusSeconds(hardTimeoutSeconds));
    }

    /**
     * 判断节点是否健康且仍有在飞任务
     *
     * @param nodeId 节点 ID
     * @param now    当前时间
     * @return 健康且繁忙返回 true
     */
    private boolean isNodeBusy(Long nodeId, LocalDateTime now) {
        if (Objects.isNull(nodeId)) {
            return false;
        }
        ExecNode node = execNodeRepository.findById(nodeId);
        if (Objects.isNull(node) || Objects.isNull(node.getLastHeartbeat())
                || node.getLastHeartbeat().isBefore(now.minusSeconds(heartbeatTimeoutSeconds))) {
            return false;
        }
        return execNodeRuntimeCache.find(node.getNodeName())
                .map(runtime -> Objects.nonNull(runtime.inFlight()) && runtime.inFlight() > 0)
                .orElse(false);
    }

    /**
     * 取执行记录最近一次可观测活动时间
     *
     * @param execution 执行记录
     * @return 最近活动时间，均无返回 null
     */
    private LocalDateTime lastActivity(TaskExecution execution) {
        LocalDateTime updatedAt = execution.getUpdatedAt();
        LocalDateTime startTime = execution.getStartTime();
        if (Objects.isNull(updatedAt)) {
            return startTime;
        }
        if (Objects.nonNull(startTime) && startTime.isAfter(updatedAt)) {
            return startTime;
        }
        return updatedAt;
    }
}
