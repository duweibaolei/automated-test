package com.dwl.dao.quality.infrastructure.acl.source;

import com.dwl.model.domain.execution.aggregate.TestTask;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 执行次数与重试口径支持测试
 * <p>
 * 覆盖每用例最终执行选择的四条路径：首次失败后重试通过取最终一条、
 * 多次失败取最后一次、空重试序号按首次执行处理、任务执行次数空值按 1 处理
 *
 * @Author ByDWL
 */
class ExecutionAttemptSupportTest {

    /**
     * 首次失败后重试通过时应只保留重试通过的一条
     */
    @Test
    @DisplayName("首次失败后重试通过取最终一条")
    void keepLatestWhenRetrySucceeds() {
        List<Execution> result = ExecutionAttemptSupport.latestPerCase(
                List.of(new Execution(1L, 100L, 0), new Execution(2L, 100L, 1)),
                Execution::caseId,
                execution -> ExecutionAttemptSupport.retryIndexOf(execution.retryIndex()));

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().executionId()).isEqualTo(2L);
    }

    /**
     * 同一用例多次失败时应只保留最后一次失败
     */
    @Test
    @DisplayName("多次失败取最后一次")
    void keepLatestWhenRetryFailsAgain() {
        List<Execution> result = ExecutionAttemptSupport.latestPerCase(
                List.of(new Execution(1L, 100L, 0), new Execution(2L, 100L, 1),
                        new Execution(3L, 100L, 2)),
                Execution::caseId,
                execution -> ExecutionAttemptSupport.retryIndexOf(execution.retryIndex()));

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().executionId()).isEqualTo(3L);
    }

    /**
     * 重试序号为空时应按首次执行处理，不会覆盖空值记录的归属
     */
    @Test
    @DisplayName("空重试序号按首次执行处理")
    void treatNullRetryIndexAsFirstAttempt() {
        List<Execution> result = ExecutionAttemptSupport.latestPerCase(
                List.of(new Execution(1L, 100L, null), new Execution(2L, 100L, null),
                        new Execution(3L, 200L, 0)),
                Execution::caseId,
                execution -> ExecutionAttemptSupport.retryIndexOf(execution.retryIndex()));

        assertThat(result).hasSize(2);
        assertThat(result.get(0).executionId()).isEqualTo(2L);
        assertThat(result.get(1).executionId()).isEqualTo(3L);
    }

    /**
     * 不同用例互不影响且保持首次出现顺序
     */
    @Test
    @DisplayName("不同用例互不影响并保持出现顺序")
    void keepOrderAcrossCases() {
        List<Execution> result = ExecutionAttemptSupport.latestPerCase(
                List.of(new Execution(1L, 100L, 0), new Execution(2L, 200L, 0),
                        new Execution(3L, 100L, 1)),
                Execution::caseId,
                execution -> ExecutionAttemptSupport.retryIndexOf(execution.retryIndex()));

        assertThat(result).hasSize(2);
        assertThat(result.get(0).executionId()).isEqualTo(3L);
        assertThat(result.get(1).executionId()).isEqualTo(2L);
    }

    /**
     * 执行次数为空时应按首次执行处理
     */
    @Test
    @DisplayName("执行次数空值按 1 处理")
    void defaultAttemptNoToOneWhenNull() {
        assertThat(ExecutionAttemptSupport.attemptOf((Integer) null)).isEqualTo(1);
        assertThat(ExecutionAttemptSupport.attemptOf(3)).isEqualTo(3);
        assertThat(ExecutionAttemptSupport.retryIndexOf(null)).isZero();
        assertThat(ExecutionAttemptSupport.retryIndexOf(2)).isEqualTo(2);
        assertThat(ExecutionAttemptSupport.attemptOf(
                TestTask.builder().attemptNo(5).build())).isEqualTo(5);
        assertThat(ExecutionAttemptSupport.latestPerCase(
                List.<Execution>of(), execution -> 1L, execution -> 0)).isEmpty();
    }

    /**
     * 单条执行记录测试数据
     *
     * @param executionId 执行记录 ID
     * @param caseId      用例 ID
     * @param retryIndex  重试序号
     */
    private record Execution(long executionId, Long caseId, Integer retryIndex) {
    }
}