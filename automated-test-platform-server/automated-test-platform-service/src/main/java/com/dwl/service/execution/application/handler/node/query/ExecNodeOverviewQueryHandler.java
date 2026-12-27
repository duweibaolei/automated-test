package com.dwl.service.execution.application.handler.node.query;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.execution.ExecNodeStatus;
import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.dao.execution.mapper.execution.TaskExecutionMapper;
import com.dwl.dao.execution.mapper.node.ExecNodeMapper;
import com.dwl.model.domain.execution.aggregate.ExecNode;
import com.dwl.model.domain.execution.aggregate.ExecScalingConfig;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.repository.ExecScalingConfigRepository;
import com.dwl.service.execution.application.query.node.ExecNodeOverviewQuery;
import com.dwl.service.execution.application.vo.node.ExecNodeLoadVO;
import com.dwl.service.execution.application.vo.node.ExecNodeOverviewVO;
import com.dwl.service.execution.infrastructure.cache.ExecNodeRuntimeCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static com.dwl.common.constant.execution.ExecutionConstant.NODE_MAX_LOAD_PERCENT;

/**
 * 执行节点概览查询处理器
 * <p>
 * CQRS 读操作，组合节点表、执行记录表、Redis 运行态与伸缩配置，组装概览 VO；
 * 总并发容量不含停用节点，排队数为待执行状态的执行记录数
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExecNodeOverviewQueryHandler {

    /** 协作依赖：{@link ExecNodeMapper} */
    private final ExecNodeMapper execNodeMapper;
    /** 协作依赖：{@link TaskExecutionMapper} */
    private final TaskExecutionMapper taskExecutionMapper;
    /** 协作依赖：{@link ExecNodeRuntimeCache} */
    private final ExecNodeRuntimeCache execNodeRuntimeCache;
    /** 协作依赖：{@link ExecScalingConfigRepository} */
    private final ExecScalingConfigRepository execScalingConfigRepository;

    /**
     * 处理执行节点概览查询
     *
     * @param query 执行节点概览查询
     * @return 执行节点概览
     */
    public ExecNodeOverviewVO handle(ExecNodeOverviewQuery query) {
        List<ExecNode> nodes = execNodeMapper.selectList(new LambdaQueryWrapper<ExecNode>()
                .orderByAsc(ExecNode::getId));
        if (Objects.isNull(nodes)) {
            nodes = List.of();
        }
        List<ExecNodeLoadVO> loads = nodes.stream().map(this::toLoad).toList();
        int totalConcurrency = 0;
        int running = 0;
        for (ExecNodeLoadVO load : loads) {
            running += load.getInFlight();
            if (!ExecNodeStatus.DISABLED.getCode().equals(load.getStatus())) {
                totalConcurrency += load.getMaxConcurrent();
            }
        }
        Long queued = taskExecutionMapper.selectCount(new LambdaQueryWrapper<TaskExecution>()
                .eq(TaskExecution::getStatus, ExecutionTaskStatus.PENDING.getCode()));
        ExecScalingConfig config = execScalingConfigRepository.find();
        if (Objects.isNull(config)) {
            config = ExecScalingConfig.defaults();
        }
        return ExecNodeOverviewVO.builder()
                .total(nodes.size())
                .healthy(countByStatus(nodes, ExecNodeStatus.HEALTHY))
                .disabled(countByStatus(nodes, ExecNodeStatus.DISABLED))
                .offline(countByStatus(nodes, ExecNodeStatus.OFFLINE))
                .totalConcurrency(totalConcurrency)
                .runningExecutions(running)
                .queuedExecutions(Objects.isNull(queued) ? 0L : queued)
                .minInstances(config.getMinInstances())
                .maxInstances(config.getMaxInstances())
                .nodes(loads)
                .build();
    }

    /**
     * 统计指定状态的节点数
     *
     * @param nodes  节点列表
     * @param status 节点状态
     * @return 节点数
     */
    private int countByStatus(List<ExecNode> nodes, ExecNodeStatus status) {
        return (int) nodes.stream()
                .filter(node -> status.getCode().equals(node.getStatus()))
                .count();
    }

    /**
     * 节点转运行负载，运行态缺失时回退数据库并发与零在飞
     *
     * @param node 节点
     * @return 运行负载
     */
    private ExecNodeLoadVO toLoad(ExecNode node) {
        Optional<ExecNodeRuntimeCache.NodeRuntime> runtime =
                execNodeRuntimeCache.find(node.getNodeName());
        int inFlight = runtime.map(ExecNodeRuntimeCache.NodeRuntime::inFlight)
                .orElse(0);
        int maxConcurrent = runtime.map(ExecNodeRuntimeCache.NodeRuntime::maxConcurrent)
                .filter(value -> Objects.nonNull(value) && value > 0)
                .orElseGet(() -> Objects.isNull(node.getMaxConcurrent()) ? 1 : node.getMaxConcurrent());
        return ExecNodeLoadVO.builder()
                .id(node.getId())
                .nodeName(node.getNodeName())
                .status(node.getStatus())
                .inFlight(Math.max(0, inFlight))
                .maxConcurrent(maxConcurrent)
                .loadPercent(loadPercent(inFlight, maxConcurrent))
                .build();
    }

    /**
     * 计算负载百分比，结果限制在 0-100
     *
     * @param inFlight      在飞任务数
     * @param maxConcurrent 最大并发
     * @return 负载百分比
     */
    private int loadPercent(int inFlight, int maxConcurrent) {
        if (maxConcurrent <= 0 || inFlight <= 0) {
            return 0;
        }
        long percent = Math.round(inFlight * 100.0 / maxConcurrent);
        return (int) Math.min(NODE_MAX_LOAD_PERCENT, percent);
    }
}
