package com.dwl.service.agent.application.handler;

import com.dwl.ai.client.AiServiceClient;
import com.dwl.ai.client.dto.agent.AgentMemoryCandidate;
import com.dwl.ai.client.dto.agent.AgentRunResult;
import com.dwl.common.transaction.IndependentTransactionExecutor;
import com.dwl.model.domain.agent.repository.AgentConversationRepository;
import com.dwl.model.domain.agent.repository.AgentMemoryRepository;
import com.dwl.model.domain.agent.repository.AgentToolCallRepository;
import com.dwl.service.agent.application.handler.memory.AgentMemoryPersistenceSupport;
import com.dwl.service.agent.infrastructure.ai.AgentMemoryEmbeddingAdapter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Agent 编排命令处理器回写测试
 * <p>
 * 覆盖 TD-208：终态回写三张表在同一事务内完成，记忆唯一键冲突时内层直接上抛，
 * 由外层在事务之外整体重试；已回写的运行直接跳过，保证幂等
 *
 * @Author ByDWL
 */
class AgentRunCommandHandlerTest {

    private static final String RUN_ID = "run_0123456789abcdef0123456789abcdef";

    private final AgentConversationRepository agentConversationRepository =
            mock(AgentConversationRepository.class);

    private final AgentMemoryRepository agentMemoryRepository = mock(AgentMemoryRepository.class);

    private final AgentToolCallRepository agentToolCallRepository = mock(AgentToolCallRepository.class);

    private final AgentMemoryEmbeddingAdapter agentMemoryEmbeddingAdapter =
            mock(AgentMemoryEmbeddingAdapter.class);

    private final IndependentTransactionExecutor independentTransactionExecutor =
            mock(IndependentTransactionExecutor.class);

    private final AgentMemoryPersistenceSupport memoryPersistenceSupport =
            new AgentMemoryPersistenceSupport(agentMemoryRepository, agentMemoryEmbeddingAdapter);

    private final AgentRunCommandHandler handler = new AgentRunCommandHandler(
            mock(AiServiceClient.class), agentConversationRepository,
            agentToolCallRepository, memoryPersistenceSupport, independentTransactionExecutor);

    @BeforeEach
    void setUp() {
        when(independentTransactionExecutor.execute(any()))
                .thenAnswer(invocation -> ((Supplier<?>) invocation.getArgument(0)).get());
        when(agentConversationRepository.existsByRunId(RUN_ID)).thenReturn(false);
        when(agentMemoryRepository.findOne(anyString(), anyString())).thenReturn(Optional.empty());
        when(agentMemoryEmbeddingAdapter.embed(anyString())).thenReturn(Optional.empty());
    }

    @Test
    @DisplayName("记忆唯一键冲突后整体重试，三张表最终回写成功")
    void shouldRetryWholeWriteBackAfterMemoryConflict() {
        doThrow(new DuplicateKeyException("uk_agent_memory"))
                .doAnswer(invocation -> invocation.getArgument(0))
                .when(agentMemoryRepository).save(any());

        assertThatCode(() -> handler.writeBackIfTerminal(RUN_ID, result()))
                .doesNotThrowAnyException();

        verify(agentConversationRepository, times(2)).save(any());
        verify(agentMemoryRepository, times(2)).save(any());
    }

    @Test
    @DisplayName("回写冲突重试次数耗尽后异常上抛")
    void shouldThrowWhenWriteBackRetryExhausted() {
        doThrow(new DuplicateKeyException("uk_agent_memory"))
                .when(agentMemoryRepository).save(any());

        assertThatThrownBy(() -> handler.writeBackIfTerminal(RUN_ID, result()))
                .isInstanceOf(DuplicateKeyException.class);
        verify(agentConversationRepository, times(2)).save(any());
    }

    @Test
    @DisplayName("已回写的运行直接跳过，不再写任何表")
    void shouldSkipWhenAlreadyWrittenBack() {
        when(agentConversationRepository.existsByRunId(RUN_ID)).thenReturn(true);

        handler.writeBackIfTerminal(RUN_ID, result());

        verify(agentConversationRepository, never()).save(any());
        verify(agentMemoryRepository, never()).save(any());
    }

    @Test
    @DisplayName("非终态结果不回写")
    void shouldSkipNonTerminalStatus() {
        AgentRunResult result = result();
        result.setStatus("running");

        handler.writeBackIfTerminal(RUN_ID, result);

        verify(independentTransactionExecutor, never()).execute(any());
    }

    /**
     * 构造终态 Agent 运行结果
     *
     * @return 运行结果
     */
    private AgentRunResult result() {
        AgentRunResult result = new AgentRunResult();
        result.setRunId(RUN_ID);
        result.setSessionId("session-1");
        result.setStatus("success");
        result.setSummary("执行完成");
        result.setMemoryCandidates(List.of(candidate()));
        return result;
    }

    /**
     * 构造记忆候选
     *
     * @return 记忆候选
     */
    private AgentMemoryCandidate candidate() {
        AgentMemoryCandidate candidate = new AgentMemoryCandidate();
        candidate.setMemoryType("pattern");
        candidate.setSourceType("root_cause");
        candidate.setPatternKey("定位符失效");
        candidate.setPatternValue("优先使用文本定位");
        return candidate;
    }
}
