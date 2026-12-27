package com.dwl.service.agent.application.handler;

import com.dwl.ai.client.AiServiceClient;
import com.dwl.ai.client.dto.agent.*;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.agent.ToolCallStatus;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.transaction.IndependentTransactionExecutor;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.common.util.json.JsonUtils;
import com.dwl.model.domain.agent.aggregate.AgentConversation;
import com.dwl.model.domain.agent.entity.AgentToolCall;
import com.dwl.model.domain.agent.repository.AgentConversationRepository;
import com.dwl.model.domain.agent.repository.AgentToolCallRepository;
import com.dwl.service.agent.application.command.AgentRunStartCommand;
import com.dwl.service.agent.application.handler.memory.AgentMemoryPersistenceSupport;
import com.dwl.service.agent.application.handler.memory.AgentMemoryPersistenceSupport.MemoryPersistResult;
import com.dwl.service.agent.application.vo.AgentRunAcceptedVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;

import java.util.*;

import static com.dwl.common.constant.CommonConstant.EMPTY_JSON_ARRAY;
import static com.dwl.common.constant.agent.AgentConstant.*;
import static com.dwl.common.util.text.TextUtils.nullToEmpty;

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
public class AgentRunCommandHandler {

    /** 协作依赖：{@link AiServiceClient} */
    private final AiServiceClient aiServiceClient;
    /** 协作依赖：{@link AgentConversationRepository} */
    private final AgentConversationRepository agentConversationRepository;
    /** 协作依赖：{@link AgentToolCallRepository} */
    private final AgentToolCallRepository agentToolCallRepository;
    /** 协作依赖：{@link AgentMemoryPersistenceSupport} */
    private final AgentMemoryPersistenceSupport agentMemoryPersistenceSupport;
    /** 协作依赖：{@link IndependentTransactionExecutor} */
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
        for (int attempt = 1; attempt <= RUN_WRITE_BACK_MAX_ATTEMPTS; attempt++) {
            try {
                boolean written = independentTransactionExecutor.execute(
                        () -> writeBackInTransaction(runId, result));
                if (!written) {
                    log.info("Agent 运行结果已由并发请求回写，跳过：runId={}", runId);
                }
                return;
            } catch (DuplicateKeyException exception) {
                if (attempt >= RUN_WRITE_BACK_MAX_ATTEMPTS) {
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

        MemoryPersistResult memoryResult = agentMemoryPersistenceSupport
                .persistMemories(result.getMemoryCandidates());
        List<AgentToolCall> toolCalls = toToolCalls(runId, sessionId, result.getToolCalls());
        if (!toolCalls.isEmpty()) {
            agentToolCallRepository.saveAll(toolCalls);
        }
        // 向量化在事务提交后进行，避免 AI 抖动拉长事务与连接持有时间
        agentMemoryPersistenceSupport.embedAfterCommit(memoryResult.memoriesToEmbed());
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
}
