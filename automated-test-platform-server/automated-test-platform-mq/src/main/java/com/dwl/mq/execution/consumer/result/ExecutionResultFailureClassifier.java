package com.dwl.mq.execution.consumer.result;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.dao.*;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.stereotype.Component;

import java.util.Objects;

import static com.dwl.mq.execution.consumer.result.ExecutionResultFailureClassifier.Disposition.DEAD_LETTER;
import static com.dwl.mq.execution.consumer.result.ExecutionResultFailureClassifier.Disposition.RETRY;
import static com.dwl.mq.execution.consumer.result.ExecutionResultFailureClassifier.FailureType.*;

/**
 * 执行结果受理失败分类器
 * <p>
 * 只按可判定的异常类型分类：瞬时类数据访问异常、连接类异常与数据完整性异常允许有限重试，
 * 其余异常（含未知异常与代码缺陷）不重试，直接进入死信，避免把缺陷放大成重试风暴；
 * 分类结果是失败类型与处置方式的唯一来源，日志、计数与失败记录都按该结果落
 *
 * @Author ByDWL
 */
@Component
public class ExecutionResultFailureClassifier {

    /**
     * 分类受理异常
     *
     * @param cause 受理过程中抛出的异常
     * @return 分类结果
     */
    public Outcome classify(Throwable cause) {
        if (Objects.isNull(cause)) {
            return new Outcome(DEAD_LETTER, UNKNOWN);
        }
        if (cause instanceof DataIntegrityViolationException) {
            return new Outcome(RETRY, DATA);
        }
        if (cause instanceof TransientDataAccessException
                || cause instanceof RecoverableDataAccessException
                || cause instanceof PessimisticLockingFailureException
                || cause instanceof OptimisticLockingFailureException
                || cause instanceof QueryTimeoutException
                || cause instanceof CannotGetJdbcConnectionException
                || cause instanceof RedisConnectionFailureException) {
            return new Outcome(RETRY, TRANSIENT_EXHAUSTED);
        }
        return new Outcome(DEAD_LETTER, UNKNOWN);
    }

    /**
     * 受理失败的处置方式
     */
    @Schema(description = "受理失败的处置方式")
    public enum Disposition {

        /**
         * 可恢复，允许在重试预算内重投
         */
        RETRY,

        /**
         * 不可恢复或重试已耗尽，直接进入死信
         */
        DEAD_LETTER
    }

    /**
     * 受理失败类型，用于日志、计数与失败记录
     */
    @Schema(description = "受理失败类型，用于日志、计数与失败记录")
    public enum FailureType {

        /**
         * 报文无法解析，属于毒消息
         */
        POISON,

        /**
         * 报文缺失执行记录 ID，无法路由
         */
        UNROUTABLE,

        /**
         * 瞬时异常在重试预算内未恢复
         */
        TRANSIENT_EXHAUSTED,

        /**
         * 数据长度或约束类异常
         */
        DATA,

        /**
         * 未归类的异常，通常是代码缺陷
         */
        UNKNOWN
    }

    /**
     * 分类结果
     *
     * @param disposition 处置方式
     * @param type        失败类型
     */
    public record Outcome(Disposition disposition, FailureType type) {
    }
}
