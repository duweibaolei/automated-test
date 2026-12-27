package com.dwl.common.transaction;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 编号冲突重试器测试
 * <p>
 * 校验冲突后重试成功与重试次数耗尽两类行为。
 *
 * @Author ByDWL
 */
class NoCollisionRetryTest {

    private final NoCollisionRetry retry = new NoCollisionRetry();

    @Test
    @DisplayName("编号冲突后重新进入动作直到成功")
    void shouldRetryUntilSuccess() {
        AtomicInteger attempts = new AtomicInteger();

        String result = retry.execute(() -> {
            if (attempts.incrementAndGet() < 3) {
                throw new DuplicateKeyException("uk_case_no");
            }
            return "case-001";
        });

        assertThat(result).isEqualTo("case-001");
        assertThat(attempts).hasValue(3);
    }

    @Test
    @DisplayName("连续多次编号冲突后仍可重试成功")
    void shouldRetryBeyondPreviousThreeAttemptBudget() {
        AtomicInteger attempts = new AtomicInteger();

        String result = retry.execute(() -> {
            if (attempts.incrementAndGet() <= 6) {
                throw new DuplicateKeyException("uk_case_no");
            }
            return "case-007";
        });

        assertThat(result).isEqualTo("case-007");
        assertThat(attempts).hasValue(7);
    }

    @Test
    @DisplayName("重试次数耗尽后返回编号冲突错误")
    void shouldFailAfterMaxAttempts() {
        assertThatThrownBy(() -> retry.execute(() -> {
            throw new DuplicateKeyException("uk_case_no");
        }))
                .isInstanceOf(BusinessException.class)
                .extracting(exception -> ((BusinessException) exception).getCode())
                .isEqualTo(ErrorCode.CASE_NO_EXISTS.getCode());
    }
}