package com.dwl.service.execution.application.service.node;

import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.execution.aggregate.ExecNode;
import com.dwl.model.domain.execution.repository.ExecNodeRepository;
import com.dwl.service.execution.config.ExecutionProperties;
import com.dwl.service.execution.infrastructure.cache.ExecNodeRuntimeCache;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 执行节点选点器
 * <p>
 * 派发前基于数据库健康状态与 Redis 心跳运行态挑选节点：只考虑心跳未超时的健康节点，
 * 浏览器能力需匹配任务，且运行态余量 (`maxConcurrent - inFlight`) 大于 0。
 * Redis 无运行态的节点视为无新鲜余量而跳过，避免用过期的容量证据超发。
 * 候选按 `(inFlight, nodeId)` 升序返回，调用方优先选最空闲的节点
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@Schema(description = """
        执行节点选点器
        
        派发前基于数据库健康状态与 Redis 心跳运行态挑选节点：只考虑心跳未超时的健康节点，浏览器能力需匹配任务，且运行态余量 (`maxConcurrent - inFlight`) 大于 0。Redis 无运行态的节点视为无新鲜余量而跳过，避免用过期的容量证据超发。候选按 `(inFlight, nodeId)` 升序返回，调用方优先选最空闲的节点
        """)
public class ExecNodeSelector {

    /** 协作依赖：{@link ExecNodeRepository} */
    private final ExecNodeRepository execNodeRepository;
    /** 协作依赖：{@link ExecNodeRuntimeCache} */
    private final ExecNodeRuntimeCache execNodeRuntimeCache;

    /**
     * 心跳有效期秒数
     */
    private final long heartbeatTimeoutSeconds;

    /**
     * 构造函数
     *
     * @param execNodeRepository   执行节点仓储
     * @param execNodeRuntimeCache 节点运行态缓存
     * @param executionProperties  执行管控配置
     */
    public ExecNodeSelector(ExecNodeRepository execNodeRepository,
                            ExecNodeRuntimeCache execNodeRuntimeCache,
                            ExecutionProperties executionProperties) {
        this.execNodeRepository = execNodeRepository;
        this.execNodeRuntimeCache = execNodeRuntimeCache;
        this.heartbeatTimeoutSeconds = executionProperties.getNodeHeartbeatTimeoutSeconds();
    }

    /**
     * 查询可承接指定浏览器的候选节点
     *
     * @param browserType 任务浏览器类型
     * @return 按空闲度升序的候选节点
     */
    public List<Candidate> candidates(String browserType) {
        LocalDateTime threshold = LocalDateTime.now().minusSeconds(heartbeatTimeoutSeconds);
        return execNodeRepository.findHealthySince(threshold).stream()
                .map(node -> toCandidate(node, browserType))
                .flatMap(Optional::stream)
                .sorted(Comparator.comparingInt(Candidate::inFlight).thenComparing(Candidate::nodeId))
                .toList();
    }

    /**
     * 将节点转为候选，能力或余量不满足时返回空
     *
     * @param node        节点
     * @param browserType 浏览器类型
     * @return 候选节点
     */
    private Optional<Candidate> toCandidate(ExecNode node, String browserType) {
        Optional<ExecNodeRuntimeCache.NodeRuntime> runtime = execNodeRuntimeCache.find(node.getNodeName());
        if (runtime.isEmpty()) {
            log.debug("节点无新鲜运行态，跳过选点：nodeName={}", node.getNodeName());
            return Optional.empty();
        }
        ExecNodeRuntimeCache.NodeRuntime state = runtime.get();
        if (!supports(node, state, browserType)) {
            return Optional.empty();
        }
        int maxConcurrent = resolveMaxConcurrent(node, state);
        int inFlight = Objects.isNull(state.inFlight()) ? 0 : state.inFlight();
        if (maxConcurrent - inFlight <= 0) {
            return Optional.empty();
        }
        return Optional.of(new Candidate(node.getId(), node.getNodeName(), maxConcurrent, inFlight));
    }

    /**
     * 判断节点是否支持指定浏览器
     *
     * @param node        节点
     * @param state       运行态
     * @param browserType 浏览器类型
     * @return 支持返回 true
     */
    private boolean supports(ExecNode node, ExecNodeRuntimeCache.NodeRuntime state, String browserType) {
        if (!StringUtils.isNotNull(browserType)) {
            return true;
        }
        String capability = StringUtils.isNotNull(node.getBrowserTypes())
                ? node.getBrowserTypes() : state.browserType();
        if (!StringUtils.isNotNull(capability)) {
            return false;
        }
        return Arrays.stream(capability.split(","))
                .map(String::trim)
                .anyMatch(item -> item.equalsIgnoreCase(browserType.trim()));
    }

    /**
     * 解析节点最大并发，运行态优先
     *
     * @param node  节点
     * @param state 运行态
     * @return 最大并发
     */
    private int resolveMaxConcurrent(ExecNode node, ExecNodeRuntimeCache.NodeRuntime state) {
        if (Objects.nonNull(state.maxConcurrent()) && state.maxConcurrent() > 0) {
            return state.maxConcurrent();
        }
        return Objects.isNull(node.getMaxConcurrent()) ? 1 : node.getMaxConcurrent();
    }

    /**
     * 候选节点
     *
     * @param nodeId        节点 ID
     * @param nodeName      节点名
     * @param maxConcurrent 最大并发
     * @param inFlight      在飞任务数
     */
    public record Candidate(Long nodeId, String nodeName, int maxConcurrent, int inFlight) {

        /**
         * 剩余并发余量
         *
         * @return 余量
         */
        public int headroom() {
            return Math.max(0, maxConcurrent - inFlight);
        }
    }
}
