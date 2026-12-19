package com.dwl.service.test_management.application.service;

import com.dwl.common.transaction.IndependentTransactionExecutor;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.service.test_management.application.dto.GeneratedCaseWriteResult;
import com.dwl.service.test_management.application.port.dto.AiGeneratedCaseDraft;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 生成用例落库器测试
 * <p>
 * 覆盖 TD-208：每条用例在独立事务中落库，单条唯一键冲突只影响该条并计入跳过，
 * 其余条目正常落库，保持「部分成功」语义
 *
 * @Author ByDWL
 */
class GeneratedTestCaseWriterTest {

    private final TestCaseRepository testCaseRepository = mock(TestCaseRepository.class);

    private final IndependentTransactionExecutor independentTransactionExecutor =
            mock(IndependentTransactionExecutor.class);

    private final GeneratedTestCaseWriter writer = new GeneratedTestCaseWriter(
            testCaseRepository, independentTransactionExecutor);

    private final AtomicInteger caseNoSequence = new AtomicInteger();

    @BeforeEach
    void setUp() {
        when(independentTransactionExecutor.execute(any()))
                .thenAnswer(invocation -> ((Supplier<?>) invocation.getArgument(0)).get());
        when(testCaseRepository.findByModuleAndNames(anyString(), anyList())).thenReturn(List.of());
        when(testCaseRepository.findMaxCaseNoNumber())
                .thenAnswer(invocation -> (long) caseNoSequence.incrementAndGet());
    }

    @Test
    @DisplayName("单条唯一键冲突只跳过该条，其余条目落库")
    void shouldKeepPartialSuccessWhenOneDraftConflicts() {
        doAnswer(invocation -> {
            TestCase testCase = invocation.getArgument(0);
            if ("用例二".equals(testCase.getCaseName())) {
                throw new DuplicateKeyException("uk_case_module_name");
            }
            return testCase;
        }).when(testCaseRepository).save(any(TestCase.class));

        GeneratedCaseWriteResult result = writer.write("订单模块", List.of(), "AI 生成用例",
                null, "llm", List.of(draft("用例一"), draft("用例二"), draft("用例三")));

        assertThat(result.getCreated()).extracting(TestCase::getCaseName)
                .containsExactly("用例一", "用例三");
        assertThat(result.getSkipped()).containsExactly("用例二");
        verify(independentTransactionExecutor, times(3)).execute(any());
    }

    @Test
    @DisplayName("全部条目落库成功时没有跳过项")
    void shouldPersistAllDrafts() {
        doAnswer(invocation -> invocation.getArgument(0))
                .when(testCaseRepository).save(any(TestCase.class));

        GeneratedCaseWriteResult result = writer.write("订单模块", List.of(), "AI 生成用例",
                null, "heuristic", List.of(draft("用例一"), draft("用例二")));

        assertThat(result.getCreated()).hasSize(2);
        assertThat(result.getSkipped()).isEmpty();
        verify(independentTransactionExecutor, times(2)).execute(any());
    }

    /**
     * 构造用例草稿
     *
     * @param name 用例名称
     * @return 用例草稿
     */
    private AiGeneratedCaseDraft draft(String name) {
        return AiGeneratedCaseDraft.builder()
                .name(name)
                .steps(List.of())
                .assertions(List.of())
                .build();
    }
}
