package com.dwl.service.agent.application.handler;

import com.dwl.ai.client.AiServiceClient;
import com.dwl.ai.client.dto.agent.*;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.agent.AgentMemorySourceType;
import com.dwl.common.enums.agent.ToolCallStatus;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.transaction.IndependentTransactionExecutor;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.common.util.json.JsonUtils;
import com.dwl.model.domain.agent.aggregate.AgentConversation;
import com.dwl.model.domain.agent.aggregate.AgentMemory;
import com.dwl.model.domain.agent.entity.AgentToolCall;
import com.dwl.model.domain.agent.repository.AgentConversationRepository;
import com.dwl.model.domain.agent.repository.AgentMemoryRepository;
import com.dwl.model.domain.agent.repository.AgentToolCallRepository;
import com.dwl.service.agent.application.command.AgentRunStartCommand;
import com.dwl.service.agent.application.vo.AgentRunAcceptedVO;
import com.dwl.service.agent.infrastructure.ai.AgentMemoryEmbeddingAdapter;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.core.JacksonException;

import java.util.*;

import static com.dwl.common.constant.CommonConstant.EMPTY_JSON_ARRAY;
import static com.dwl.common.constant.agent.AgentConstant.*;
import static com.dwl.common.util.text.TextUtils.nullToEmpty;
import static com.dwl.common.util.text.TextUtils.trimAndTruncate;

/**
 * Agent 编排命令处理器
 * <p>
 * 写操作：触发异步编排并在终态时幂等回写三张表 (agent_conversation 汇总行、agent_memory、
 * agent_tool_call)；runId 作为 AI 侧与本地回写的幂等键
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        Agent 编排命令处理器
        
        写操作：触发异步编排并在终态时幂等回写三张表 (agent_conversation 汇总行、agent_memory、agent_tool_call)；runId 作为 AI 侧与本地回写的幂等键
        """)
public class AgentRunCommandHandler {

    /**
     * 终态回写最大尝试次数（含首次），冲突后整体重试
     */
    private static final int WRITE_BACK_MAX_ATTEMPTS = 2;

    /**
     * 模式值最大长度
     */
    private static final int MAX_PATTERN_VALUE_LENGTH = 2000;

    private final AiServiceClient aiServiceClient;
    private final AgentConversationRepository agentConversationRepository;
    private final AgentMemoryRepository agentMemoryRepository;
    private final AgentToolCallRepository agentToolCallRepository;
    private final AgentMemoryEmbeddingAdapter agentMemoryEmbeddingAdapter;
    private final IndependentTransactionExecutor independentTransactionExecutor;

    /**
     * 生成编排运行 ID
     * <p>
     * 格式为 run_ 加 32 位小写十六进制，共 36 字符
     *
     * @return 编排运行 ID
     */
    static String generateRunId() {
        return RUN_ID_PREFIX + UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 处理触发 Agent 异步编排命令
     *
     * @param command 触发编排命令
     * @return 受理结果
     */
    public AgentRunAcceptedVO handle(AgentRunStartCommand command) {
        String runId = generateRunId();
        AgentRunAccepted accepted = aiServiceClient.submitAgentRun(toAiRequest(runId, command));
        if (!runId.equals(accepted.getRunId())) {
            log.warn("AI 返回的 Agent runId 与预期不一致：expected={}，actual={}",
                    runId, accepted.getRunId());
        }
        saveUserMessage(runId, command);
        log.info("Agent 运行已提交：runId={}，status={}", runId, accepted.getStatus());
        return BeanCopyUtils.copy(accepted, AgentRunAcceptedVO.class,
                (source, target) -> target.setRunId(runId));
    }

    /**
     * 终态时幂等回写三张表
     * <p>
     * 整次回写放在独立事务中执行，三张表保持同一事务边界；唯一键冲突时只回滚本次回写，
     * 由本方法在事务之外整体重试。重试时并发写入方已提交，记忆改走命中累加分支，不再插入
     *
     * @param runId  编排运行 ID
     * @param result AI 运行结果
     */
    public void writeBackIfTerminal(String runId, AgentRunResult result) {
        if (Objects.isNull(result) || !TERMINAL_RUN_STATUSES.contains(result.getStatus())) {
            return;
        }
        for (int attempt = 1; attempt <= WRITE_BACK_MAX_ATTEMPTS; attempt++) {
            try {
                boolean written = independentTransactionExecutor.execute(
                        () -> writeBackInTransaction(runId, result));
                if (!written) {
                    log.info("Agent 运行结果已由并发请求回写，跳过：runId={}", runId);
                }
                return;
            } catch (DuplicateKeyException exception) {
                if (attempt >= WRITE_BACK_MAX_ATTEMPTS) {
                    log.error("Agent 运行结果回写冲突，重试次数已耗尽：runId={}，attempts={}",
                            runId, attempt, exception);
                    throw exception;
                }
                log.warn("Agent 运行结果回写冲突，准备整体重试：runId={}，attempt={}", runId, attempt);
            }
        }
    }

    /**
     * 在独立事务内幂等回写三张表
     *
     * @param runId  编排运行 ID
     * @param result AI 运行结果
     * @return 本次是否实际回写，已回写时返回 false
     */
    private boolean writeBackInTransaction(String runId, AgentRunResult result) {
        if (agentConversationRepository.existsByRunId(runId)) {
            return false;
        }
        writeBack(runId, result);
        return true;
    }

    /**
     * 终态回写三张表
     *
     * @param runId  编排运行 ID
     * @param result AI 运行结果
     */
    private void writeBack(String runId, AgentRunResult result) {
        String sessionId = nullToEmpty(result.getSessionId());
        AgentConversation master = AgentConversation.createMasterMessage(
                sessionId, runId, nullToEmpty(result.getSummary()), null, result.getModelVersion(), null);
        master.setSubResults(toJson(result.getResults()));
        agentConversationRepository.save(master);

        MemoryPersistResult memoryResult = persistMemories(result.getMemoryCandidates());
        List<AgentToolCall> toolCalls = toToolCalls(runId, sessionId, result.getToolCalls());
        if (!toolCalls.isEmpty()) {
            agentToolCallRepository.saveAll(toolCalls);
        }
        // 向量化在事务提交后进行，避免 AI 抖动拉长事务与连接持有时间
        embedAfterCommit(memoryResult.memoriesToEmbed());
        log.info("Agent 运行结果已回写：runId={}，status={}，memories={}，toolCalls={}",
                runId, result.getStatus(), memoryResult.persistedCount(), toolCalls.size());
    }

    /**
     * 组装 AI 服务请求
     *
     * @param runId   编排运行 ID
     * @param command 触发编排命令
     * @return AI 服务请求
     */
    private AgentRunRequest toAiRequest(String runId, AgentRunStartCommand command) {
        return BeanCopyUtils.copy(command, AgentRunRequest.class,
                (source, target) -> target.setRunId(runId));
    }

    /**
     * 落库用户原始消息
     * <p>
     * 轮询响应不包含用户原文，因此在受理时把用户原文与 runId 绑定落库，终态回写只补 master 汇总
     *
     * @param runId   编排运行 ID
     * @param command 触发编排命令
     */
    private void saveUserMessage(String runId, AgentRunStartCommand command) {
        AgentConversation userMessage = AgentConversation.createUserMessage(
                nullToEmpty(command.getSessionId()), runId, nullToEmpty(command.getText()),
                null, null, null);
        agentConversationRepository.save(userMessage);
    }

    /**
     * 按去重键落库记忆候选
     * <p>
     * 去重键为 (sourceType，patternKey)；命中已有记忆时递增命中次数并累加置信度，不覆盖原有模式值；
     * 只有类型、来源、键与值都通过准入规则的候选才会落库
     *
     * @param candidates 记忆候选
     * @return 落库条数与待向量化记忆
     */
    private MemoryPersistResult persistMemories(List<AgentMemoryCandidate> candidates) {
        if (Objects.isNull(candidates) || candidates.isEmpty()) {
            return new MemoryPersistResult(0, List.of());
        }
        int count = 0;
        List<AgentMemory> memoriesToEmbed = new ArrayList<>();
        for (AgentMemoryCandidate candidate : candidates) {
            AgentMemory memory = persistMemory(candidate);
            if (Objects.isNull(memory)) {
                continue;
            }
            count++;
            if (!memory.hasEmbedding()) {
                memoriesToEmbed.add(memory);
            }
        }
        return new MemoryPersistResult(count, memoriesToEmbed);
    }

    /**
     * 落库单条记忆候选
     *
     * @param candidate 记忆候选
     * @return 落库后的记忆，未通过准入时为 null
     */
    private AgentMemory persistMemory(AgentMemoryCandidate candidate) {
        if (!isPersistable(candidate)) {
            return null;
        }
        String sourceType = candidate.getSourceType().trim();
        String patternKey = candidate.getPatternKey().trim();
        String patternValue = trimAndTruncate(candidate.getPatternValue(), MAX_PATTERN_VALUE_LENGTH);

        Optional<AgentMemory> existing = agentMemoryRepository.findOne(sourceType, patternKey);
        if (existing.isPresent()) {
            AgentMemory memory = existing.get();
            memory.hit();
            agentMemoryRepository.save(memory);
            return memory;
        }

        AgentMemory memory = AgentMemory.create(candidate.getMemoryType(), sourceType, null,
                patternKey, patternValue, null);
        // 并发写入的唯一键冲突直接上抛：由调用方在事务之外整体重试，重试时走上面的命中累加分支
        agentMemoryRepository.save(memory);
        return memory;
    }

    /**
     * 事务提交后补算向量
     * <p>
     * 有事务时注册 afterCommit，无事务时（单测或非代理调用）立即执行；向量化失败只告警，
     * 记忆文本已在事务内落库，后续同键命中会再次尝试补算
     *
     * @param memories 待向量化记忆
     */
    private void embedAfterCommit(List<AgentMemory> memories) {
        if (memories.isEmpty()) {
            return;
        }
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            embedAndUpdate(memories);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                embedAndUpdate(memories);
            }
        });
    }

    /**
     * 向量化并回写向量字段
     *
     * @param memories 待向量化记忆
     */
    private void embedAndUpdate(List<AgentMemory> memories) {
        for (AgentMemory memory : memories) {
            try {
                embedQuietly(memory);
                if (memory.hasEmbedding()) {
                    agentMemoryRepository.updateEmbedding(memory);
                }
            } catch (RuntimeException exception) {
                log.warn("记忆向量回写失败：sourceType={}，patternKey={}，reason={}",
                        memory.getSourceType(), memory.getPatternKey(), exception.getMessage());
            }
        }
    }

    /**
     * 记忆准入判定
     * <p>
     * 只沉淀可复用的结论与偏好：记忆类型与来源类型必须在白名单内，模式键与模式值都不能为空
     *
     * @param candidate 记忆候选
     * @return 是否允许落库
     */
    private boolean isPersistable(AgentMemoryCandidate candidate) {
        if (Objects.isNull(candidate) || !StringUtils.isNotNull(candidate.getMemoryType())
                || !ALLOWED_MEMORY_TYPES.contains(candidate.getMemoryType().trim())) {
            return false;
        }
        if (!StringUtils.isNotNull(candidate.getSourceType())
                || !StringUtils.isNotNull(candidate.getPatternKey())
                || !StringUtils.isNotNull(candidate.getPatternValue())) {
            return false;
        }
        String sourceType = candidate.getSourceType().trim();
        return Arrays.stream(AgentMemorySourceType.values())
                .anyMatch(type -> type.getCode().equals(sourceType));
    }

    /**
     * 静默向量化
     * <p>
     * 向量化失败只告警，记忆仍然落库；后续同键命中时会再次尝试补算
     *
     * @param memory 记忆
     */
    private void embedQuietly(AgentMemory memory) {
        try {
            agentMemoryEmbeddingAdapter.embed(memory.memoryText())
                    .ifPresent(embedding -> memory.applyEmbedding(embedding.embeddingModel(),
                            embedding.dim(), embedding.embedding(), embedding.contentChecksum()));
        } catch (RuntimeException exception) {
            log.warn("记忆向量化失败，将不保存向量：sourceType={}，patternKey={}，reason={}",
                    memory.getSourceType(), memory.getPatternKey(), exception.getMessage());
        }
    }

    /**
     * 工具调用留痕转实体
     *
     * @param runId     编排运行 ID
     * @param sessionId 会话 ID
     * @param traces    工具调用留痕
     * @return 工具调用实体列表
     */
    private List<AgentToolCall> toToolCalls(String runId, String sessionId,
                                            List<AgentToolCallTrace> traces) {
        if (Objects.isNull(traces) || traces.isEmpty()) {
            return List.of();
        }
        return traces.stream()
                .filter(Objects::nonNull)
                .map(trace -> AgentToolCall.create(
                        StringUtils.isNotNull(trace.getRunId()) ? trace.getRunId() : runId,
                        StringUtils.isNotNull(trace.getSessionId()) ? trace.getSessionId() : sessionId,
                        trace.getAgentType(), trace.getToolName(), trace.getInputHash(),
                        trace.getOutputHash(), trace.getLatencyMs(), statusOrDefault(trace.getStatus()),
                        trace.getErrorMessage()))
                .toList();
    }

    /**
     * 状态缺省为成功
     *
     * @param status 原始状态
     * @return 状态编码
     */
    private String statusOrDefault(String status) {
        return StringUtils.isNotNull(status) ? status : ToolCallStatus.SUCCESS.getCode();
    }

    /**
     * 结果序列化为 JSON
     *
     * @param results 子任务结果
     * @return JSON 文本
     */
    private String toJson(List<Map<String, Object>> results) {
        if (Objects.isNull(results) || results.isEmpty()) {
            return EMPTY_JSON_ARRAY;
        }
        try {
            return JsonUtils.defaultMapper().writeValueAsString(results);
        } catch (JacksonException exception) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Agent 运行结果序列化失败", exception);
        }
    }

    /**
     * 记忆落库结果
     *
     * @param persistedCount  落库条数
     * @param memoriesToEmbed 待向量化记忆
     */
    private record MemoryPersistResult(int persistedCount, List<AgentMemory> memoriesToEmbed) {
    }
}
