package com.dwl.mq.execution.consumer.result;

import com.dwl.mq.execution.consumer.result.ExecutionResultFailureClassifier.Disposition;
import com.dwl.mq.execution.consumer.result.ExecutionResultFailureClassifier.FailureType;
import com.dwl.mq.execution.consumer.result.ExecutionResultFailureClassifier.Outcome;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.dao.RecoverableDataAccessException;

import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 执行结果受理失败分类器测试
 * <p>
 * 覆盖 TD-192 的失败分类矩阵：瞬时异常与数据完整性异常允许重试，未知异常与空异常直接死信
 *
 * @Author ByDWL
 */
class ExecutionResultFailureClassifierTest {

    private final ExecutionResultFailureClassifier classifier = new ExecutionResultFailureClassifier();

    @Test
    @DisplayName("瞬时数据访问异常允许重试")
    void shouldRetryTransientFailure() {
        Outcome outcome = classifier.classify(new QueryTimeoutException("查询超时"));

        assertThat(outcome.disposition()).isEqualTo(Disposition.RETRY);
        assertThat(outcome.type()).isEqualTo(FailureType.TRANSIENT_EXHAUSTED);
    }

    @Test
    @DisplayName("可恢复异常允许重试")
    void shouldRetryRecoverableFailure() {
        Outcome outcome = classifier.classify(new RecoverableDataAccessException("连接中断"));

        assertThat(outcome.disposition()).isEqualTo(Disposition.RETRY);
    }

    @Test
    @DisplayName("数据完整性异常按数据类失败允许重试")
    void shouldRetryDataIntegrityFailure() {
        Outcome outcome = classifier.classify(new DataIntegrityViolationException("Data too long for column"));

        assertThat(outcome.disposition()).isEqualTo(Disposition.RETRY);
        assertThat(outcome.type()).isEqualTo(FailureType.DATA);
    }

    @Test
    @DisplayName("包装在原因链中的数据截断异常按数据类失败允许重试")
    void shouldRetryWrappedDataTruncationFailure() {
        RuntimeException wrapped = new RuntimeException("批处理刷新失败", new SQLException("Data too long", "22001"));

        Outcome outcome = classifier.classify(wrapped);

        assertThat(outcome.disposition()).isEqualTo(Disposition.RETRY);
        assertThat(outcome.type()).isEqualTo(FailureType.DATA);
    }

    @Test
    @DisplayName("包装在原因链中的事务回滚异常按瞬态失败允许重试")
    void shouldRetryWrappedTransactionRollbackFailure() {
        RuntimeException wrapped = new RuntimeException("事务回滚", new SQLException("死锁回滚", "40001"));

        Outcome outcome = classifier.classify(wrapped);

        assertThat(outcome.disposition()).isEqualTo(Disposition.RETRY);
        assertThat(outcome.type()).isEqualTo(FailureType.TRANSIENT_EXHAUSTED);
    }

    @Test
    @DisplayName("未知异常直接进入死信")
    void shouldDeadLetterUnknownFailure() {
        Outcome outcome = classifier.classify(new IllegalStateException("空指针"));

        assertThat(outcome.disposition()).isEqualTo(Disposition.DEAD_LETTER);
        assertThat(outcome.type()).isEqualTo(FailureType.UNKNOWN);
    }

    @Test
    @DisplayName("空异常直接进入死信")
    void shouldDeadLetterNullFailure() {
        Outcome outcome = classifier.classify(null);

        assertThat(outcome.disposition()).isEqualTo(Disposition.DEAD_LETTER);
        assertThat(outcome.type()).isEqualTo(FailureType.UNKNOWN);
    }
}
