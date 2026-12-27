package com.dwl.service.execution.infrastructure.cache;

import com.dwl.model.domain.execution.port.execution.ExecutionLogEntry;
import com.dwl.model.domain.execution.port.execution.log.ExecutionLogStore;
import com.dwl.service.execution.config.ExecutionProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.system.RedisKey.EXECUTION_LOG;

/**
 * Redis 执行日志存储
 * <p>
 * 每个执行记录一个列表键，追加日志后裁剪到最大条数并刷新过期时间；不做持久化建表
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RedisExecutionLogStore implements ExecutionLogStore {

    /** 协作依赖：{@link StringRedisTemplate} */
    private final StringRedisTemplate stringRedisTemplate;
    /** 协作依赖：{@link ObjectMapper} */
    private final ObjectMapper objectMapper;
    /** 协作依赖：{@link ExecutionProperties} */
    private final ExecutionProperties executionProperties;
    /** 协作依赖：{@link ExecutionActivityCache} */
    private final ExecutionActivityCache executionActivityCache;

    /**
     * 追加一条日志
     *
     * @param entry 日志条目
     */
    @Override
    public void append(ExecutionLogEntry entry) {
        if (Objects.isNull(entry) || Objects.isNull(entry.executionId())) {
            return;
        }
        String key = keyOf(entry.executionId());
        try {
            stringRedisTemplate.opsForList().rightPush(key, objectMapper.writeValueAsString(entry));
            // 日志写入成功即视为执行记录仍有运行信号，供超时回收判活
            executionActivityCache.touch(entry.executionId());
            stringRedisTemplate.opsForList().trim(key, -executionProperties.getLog().getMaxEntries(), -1);
            stringRedisTemplate.expire(key, Duration.ofDays(executionProperties.getLog().getRetentionDays()));
        } catch (Exception e) {
            log.warn("执行日志写入失败：executionId={}, seq={}",
                    entry.executionId(), entry.seq(), e);
        }
    }

    /**
     * 读取指定序号之后的新增日志
     *
     * @param executionId 执行记录 ID
     * @param afterSeq    起始序号（不含）
     * @param limit       最大返回条数
     * @return 日志条目列表
     */
    @Override
    public List<ExecutionLogEntry> listAfter(Long executionId, long afterSeq, int limit) {
        if (Objects.isNull(executionId) || limit <= 0) {
            return List.of();
        }
        List<String> raw = stringRedisTemplate.opsForList().range(keyOf(executionId), 0, -1);
        if (Objects.isNull(raw) || raw.isEmpty()) {
            return List.of();
        }
        List<ExecutionLogEntry> entries = new ArrayList<>(Math.min(limit, raw.size()));
        for (String item : raw) {
            if (entries.size() >= limit) {
                break;
            }
            try {
                ExecutionLogEntry entry = objectMapper.readValue(item, ExecutionLogEntry.class);
                if (Objects.nonNull(entry) && Objects.nonNull(entry.seq()) && entry.seq() > afterSeq) {
                    entries.add(entry);
                }
            } catch (Exception e) {
                log.debug("执行日志反序列化失败，已跳过：executionId={}", executionId);
            }
        }
        return entries;
    }

    /**
     * 构造日志键
     *
     * @param executionId 执行记录 ID
     * @return Redis 键
     */
    private String keyOf(Long executionId) {
        return EXECUTION_LOG + executionId;
    }
}
