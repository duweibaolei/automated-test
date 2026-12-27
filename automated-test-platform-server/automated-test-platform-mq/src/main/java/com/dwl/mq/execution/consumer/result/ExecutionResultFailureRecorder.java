package com.dwl.mq.execution.consumer.result;

import com.dwl.model.domain.execution.port.failure.ExecutionResultFailurePort;
import com.dwl.mq.config.ExecutionResultRetryProperties;
import com.dwl.mq.execution.consumer.result.ExecutionResultFailureClassifier.FailureType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

import static com.dwl.common.constant.execution.ExecutionConstant.EXECUTION_ERROR_SUMMARY_MAX_LENGTH;
import static com.dwl.common.util.text.TextUtils.nullToEmpty;
import static com.dwl.common.util.text.TextUtils.trimAndTruncate;

/**
 * 执行结果受理失败记录器
 * <p>
 * 结果消息进入死信时统一在此落一条 ERROR 日志、累加失败计数并按配置写入失败记录；
 * 计数按失败类型分别累计，供线程内告警与测试读取。失败记录写入使用独立事务，
 * 写入异常只告警，不影响消息确认与死信
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExecutionResultFailureRecorder {

    /**
     * 各失败类型的累计条数
     */
    private final Map<FailureType, LongAdder> counters = new ConcurrentHashMap<>();

    /** 协作依赖：{@link ExecutionResultFailurePort} */
    private final ExecutionResultFailurePort executionResultFailurePort;
    /** 协作依赖：{@link ExecutionResultRetryProperties} */
    private final ExecutionResultRetryProperties properties;

    /**
     * 记录一条进入死信的结果消息
     *
     * @param type        失败类型
     * @param executionId 执行记录 ID，可为空
     * @param eventId     消息事件 ID
     * @param cause       失败异常，可为空
     * @param attempt     已投递次数
     */
    public void record(FailureType type, Long executionId, String eventId, Throwable cause, int attempt) {
        counters.computeIfAbsent(type, key -> new LongAdder()).increment();
        String errorClass = Objects.isNull(cause) ? "" : cause.getClass().getName();
        String errorSummary = trimAndTruncate(nullToEmpty(Objects.isNull(cause) ? null : cause.getMessage()),
                EXECUTION_ERROR_SUMMARY_MAX_LENGTH);
        if (Objects.isNull(cause)) {
            log.error("执行结果消息进入死信：type={}，executionId={}，eventId={}，attempt={}，errorClass={}",
                    type, executionId, eventId, attempt, errorClass);
        } else {
            log.error("执行结果消息进入死信：type={}，executionId={}，eventId={}，attempt={}，errorClass={}",
                    type, executionId, eventId, attempt, errorClass, cause);
        }
        persistFailure(type, executionId, eventId, errorClass, errorSummary, attempt);
    }

    /**
     * 查询指定失败类型的累计条数
     *
     * @param type 失败类型
     * @return 累计条数
     */
    public long count(FailureType type) {
        LongAdder counter = counters.get(type);
        return Objects.isNull(counter) ? 0L : counter.sum();
    }

    /**
     * 查询全部死信累计条数
     *
     * @return 累计条数
     */
    public long totalCount() {
        return counters.values().stream().mapToLong(LongAdder::sum).sum();
    }

    /**
     * 按配置写入失败记录
     *
     * @param type         失败类型
     * @param executionId  执行记录 ID
     * @param eventId      消息事件 ID
     * @param errorClass   失败异常类名
     * @param errorSummary 失败摘要
     * @param attempt      已投递次数
     */
    private void persistFailure(FailureType type, Long executionId, String eventId,
                                String errorClass, String errorSummary, int attempt) {
        if (!properties.isPersistFailureRecord()) {
            return;
        }
        try {
            executionResultFailurePort.record(executionId, eventId, errorClass, errorSummary, attempt);
        } catch (RuntimeException exception) {
            log.error("执行结果受理失败记录写入失败：type={}，executionId={}，eventId={}",
                    type, executionId, eventId, exception);
        }
    }
}
