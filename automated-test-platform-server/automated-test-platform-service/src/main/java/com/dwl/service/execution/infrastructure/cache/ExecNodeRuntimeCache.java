package com.dwl.service.execution.infrastructure.cache;

import com.dwl.model.domain.execution.port.node.ExecNodeHeartbeatData;
import com.dwl.service.execution.config.ExecutionProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static com.dwl.common.constant.execution.ExecutionConstant.*;
import static com.dwl.common.constant.system.RedisKey.EXEC_NODE_RUNTIME;

/**
 * 执行节点运行态缓存
 * <p>
 * 将心跳带来的运行态写入 Redis，键 `atp:node:runtime:{nodeName}`，默认 90 秒过期；
 * 过期即代表节点已无最新心跳，与离线扫描的 90 秒阈值保持一致。
 * 运行态只覆盖内存型瞬时数据 (在飞任务数)，不落库，不新增表
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@Schema(description = """
        执行节点运行态缓存
        
        将心跳带来的运行态写入 Redis，键 `atp:node:runtime:{nodeName}`，默认 90 秒过期；过期即代表节点已无最新心跳，与离线扫描的 90 秒阈值保持一致。运行态只覆盖内存型瞬时数据 (在飞任务数)，不落库，不新增表
        """)
public class ExecNodeRuntimeCache {

    private final StringRedisTemplate redisTemplate;

    /**
     * 运行态过期秒数
     */
    private final long ttlSeconds;

    /**
     * 构造函数
     *
     * @param redisTemplate       Redis 模板
     * @param executionProperties 执行管控配置
     */
    public ExecNodeRuntimeCache(StringRedisTemplate redisTemplate,
                                ExecutionProperties executionProperties) {
        this.redisTemplate = redisTemplate;
        this.ttlSeconds = executionProperties.getNodeRuntimeTtlSeconds();
    }

    /**
     * 刷新节点运行态
     * <p>
     * Redis 不可用时不阻断心跳落库，只记录告警
     *
     * @param nodeName  节点名
     * @param heartbeat 心跳数据
     */
    public void refresh(String nodeName, ExecNodeHeartbeatData heartbeat) {
        Map<String, String> runtime = new HashMap<>();
        runtime.put(RUNTIME_FIELD_IN_FLIGHT, String.valueOf(Objects.isNull(heartbeat.inFlight()) ? 0 : heartbeat.inFlight()));
        runtime.put(RUNTIME_FIELD_MAX_CONCURRENT,
                String.valueOf(Objects.isNull(heartbeat.maxConcurrent()) ? 1 : heartbeat.maxConcurrent()));
        runtime.put(RUNTIME_FIELD_BROWSER_TYPE, Objects.isNull(heartbeat.browserType()) ? "" : heartbeat.browserType());
        runtime.put(RUNTIME_FIELD_EVENT, Objects.isNull(heartbeat.event()) ? "" : heartbeat.event());
        runtime.put(RUNTIME_FIELD_REPORTED_AT,
                Objects.isNull(heartbeat.reportedAt()) ? "" : heartbeat.reportedAt().toString());
        runtime.put(RUNTIME_FIELD_ACCEPTED_AT, LocalDateTime.now().toString());
        String key = EXEC_NODE_RUNTIME + nodeName;
        try {
            redisTemplate.opsForHash().putAll(key, runtime);
            redisTemplate.expire(key, Duration.ofSeconds(ttlSeconds));
        } catch (Exception e) {
            log.warn("节点运行态写入 Redis 失败，已忽略：nodeName={}", nodeName, e);
        }
    }

    /**
     * 读取节点运行态
     * <p>
     * 运行态已过期或 Redis 不可用时返回空，调用方据此把节点视为无新鲜余量
     *
     * @param nodeName 节点名
     * @return 运行态
     */
    public Optional<NodeRuntime> find(String nodeName) {
        if (Objects.isNull(nodeName) || nodeName.isBlank()) {
            return Optional.empty();
        }
        try {
            Map<Object, Object> runtime = redisTemplate.opsForHash().entries(EXEC_NODE_RUNTIME + nodeName);
            if (Objects.isNull(runtime) || runtime.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(new NodeRuntime(
                    toInt(runtime.get(RUNTIME_FIELD_IN_FLIGHT)),
                    toInt(runtime.get(RUNTIME_FIELD_MAX_CONCURRENT)),
                    Objects.isNull(runtime.get(RUNTIME_FIELD_BROWSER_TYPE)) ? "" : String.valueOf(runtime.get(RUNTIME_FIELD_BROWSER_TYPE))));
        } catch (Exception e) {
            log.warn("节点运行态读取失败，视为无新鲜余量：nodeName={}", nodeName, e);
            return Optional.empty();
        }
    }

    /**
     * 解析整型运行态字段
     *
     * @param value 原始值
     * @return 整数，非法时为 0
     */
    private int toInt(Object value) {
        if (Objects.isNull(value)) {
            return 0;
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * 节点运行态快照
     *
     * @param inFlight      在飞任务数
     * @param maxConcurrent 最大并发
     * @param browserType   浏览器类型
     */
    public record NodeRuntime(Integer inFlight, Integer maxConcurrent, String browserType) {
    }
}
