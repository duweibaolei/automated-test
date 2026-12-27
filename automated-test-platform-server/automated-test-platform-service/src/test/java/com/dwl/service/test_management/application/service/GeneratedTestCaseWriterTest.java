package com.dwl.service.test_management.application.service;

import com.dwl.common.transaction.IndependentTransactionExecutor;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.port.login.TestLoginConfig;
import com.dwl.model.domain.test_management.port.login.TestLoginConfigPort;
import com.dwl.model.domain.test_management.port.login.TestUserAccount;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.service.test_management.application.dto.GeneratedCaseWriteResult;
import com.dwl.service.test_management.application.port.dto.AiGeneratedCaseDraft;
import com.dwl.service.test_management.application.service.testcase.generation.GeneratedCaseElementBinder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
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

    private final TestLoginConfigPort testLoginConfigPort = mock(TestLoginConfigPort.class);

    private final GeneratedCaseElementBinder generatedCaseElementBinder =
            mock(GeneratedCaseElementBinder.class);

    private final GeneratedTestCaseWriter writer = new GeneratedTestCaseWriter(
            testCaseRepository, independentTransactionExecutor, testLoginConfigPort,
            generatedCaseElementBinder);

    private final AtomicInteger caseNoSequence = new AtomicInteger();

    @BeforeEach
    void setUp() {
        when(independentTransactionExecutor.execute(any()))
                .thenAnswer(invocation -> ((Supplier<?>) invocation.getArgument(0)).get());
        when(testCaseRepository.findByModuleAndNames(anyString(), anyList())).thenReturn(List.of());
        when(testCaseRepository.findMaxCaseNoNumber())
                .thenAnswer(invocation -> (long) caseNoSequence.incrementAndGet());
        when(testLoginConfigPort.load()).thenReturn(Optional.empty());
        when(generatedCaseElementBinder.bindElements(any(), any())).thenReturn(Map.of());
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
        verify(testLoginConfigPort, times(1)).load();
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

    @Test
    @DisplayName("字典存在登录配置时只读取一次并为生成用例前置登录步骤")
    void shouldLoadLoginConfigOnceAndPrependLoginStep() {
        TestLoginConfig loginConfig = new TestLoginConfig(
                "/api/login", "POST", "application/json",
                Map.of("username", "{username}", "password", "{password}"),
                "Authorization", "", "token", "token",
                new TestUserAccount("test-user", "test-password", null, null));
        when(testLoginConfigPort.load()).thenReturn(Optional.of(loginConfig));
        doAnswer(invocation -> invocation.getArgument(0))
                .when(testCaseRepository).save(any(TestCase.class));

        GeneratedCaseWriteResult result = writer.write("登录模块", List.of(), "AI 生成用例",
                null, "heuristic", List.of(draft("登录用例")));

        assertThat(result.getCreated()).hasSize(1);
        assertThat(result.getCreated().getFirst().getSteps().getFirst().getActionType())
                .isEqualTo("login");
        verify(testLoginConfigPort, times(1)).load();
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
