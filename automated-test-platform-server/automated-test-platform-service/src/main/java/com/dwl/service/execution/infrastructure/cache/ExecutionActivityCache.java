package com.dwl.service.execution.infrastructure.cache;

import com.dwl.service.execution.config.ExecutionProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Objects;

import static com.dwl.common.constant.system.RedisKey.EXECUTION_ACTIVITY;

/**
 * 执行记录活跃标记缓存
 * <p>
 * 每收到一条执行过程日志就刷新 `atp:exec:activity:{executionId}` 标记，
 * 过期时间与超时回收的基础阈值一致；标记存在说明执行记录在阈值内仍有运行信号，
 * 超时回收扫描不得回收。Redis 不可用时按活跃处理，避免基础设施故障导致误回收
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@Schema(description = """
        执行记录活跃标记缓存
        
        每收到一条执行过程日志就刷新 `atp:exec:activity:{executionId}` 标记，过期时间与超时回收的基础阈值一致；标记存在说明执行记录在阈值内仍有运行信号，超时回收扫描不得回收。Redis 不可用时按活跃处理，避免基础设施故障导致误回收
        """)
public class ExecutionActivityCache {

    /** 协作依赖：{@link StringRedisTemplate} */
    private final StringRedisTemplate redisTemplate;

    /**
     * 活跃标记过期秒数，与超时回收基础阈值一致
     */
    private final long ttlSeconds;

    /**
     * 构造函数
     *
     * @param redisTemplate       Redis 模板
     * @param executionProperties 执行管控配置
     */
    public ExecutionActivityCache(StringRedisTemplate redisTemplate, ExecutionProperties executionProperties) {
        this.redisTemplate = redisTemplate;
        this.ttlSeconds = executionProperties.getRunningTimeoutSeconds();
    }

    /**
     * 刷新执行记录的活跃标记
     *
     * @param executionId 执行记录 ID
     */
    public void touch(Long executionId) {
        if (Objects.isNull(executionId) || ttlSeconds <= 0) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(
                    EXECUTION_ACTIVITY + executionId, "1", Duration.ofSeconds(ttlSeconds));
        } catch (Exception e) {
            log.warn("执行活跃标记刷新失败，已忽略：executionId={}", executionId, e);
        }
    }

    /**
     * 判断执行记录在超时阈值内是否仍有运行信号
     * <p>
     * Redis 不可用时返回 true，宁可暂时不回收也不误回收仍在执行的长任务
     *
     * @param executionId 执行记录 ID
     * @return 有活跃标记返回 true
     */
    public boolean isActive(Long executionId) {
        if (Objects.isNull(executionId)) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(EXECUTION_ACTIVITY + executionId));
        } catch (Exception e) {
            log.warn("执行活跃标记读取失败，按活跃处理：executionId={}", executionId, e);
            return true;
        }
    }
}
