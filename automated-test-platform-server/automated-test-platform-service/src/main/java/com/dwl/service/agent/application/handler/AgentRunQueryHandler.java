package com.dwl.service.agent.application.handler;

import com.dwl.ai.client.AiServiceClient;
import com.dwl.ai.client.dto.agent.AgentMemoryCandidate;
import com.dwl.ai.client.dto.agent.AgentRunError;
import com.dwl.ai.client.dto.agent.AgentRunResult;
import com.dwl.ai.client.dto.agent.AgentToolCallTrace;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.service.agent.application.vo.AgentRunResultVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

import static com.dwl.common.constant.agent.AgentConstant.RUN_ID_PREFIX;

/**
 * Agent 运行结果查询处理器
 * <p>
 * CQRS 读操作：只轮询 AI 运行结果并转换为视图对象，不写库；终态回写由
 * {@link AgentRunCommandHandler#writeBackIfTerminal(String, AgentRunResult)} 承担
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        Agent 运行结果查询处理器
        
        CQRS 读操作：只轮询 AI 运行结果并转换为视图对象，不写库；终态回写由
        {@link AgentRunCommandHandler#writeBackIfTerminal(String, AgentRunResult)} 承担
        """)
public class AgentRunQueryHandler {

    /**
     * runId 格式：run_ + 32 位小写十六进制
     */
    private static final Pattern RUN_ID_PATTERN = Pattern.compile("^" + RUN_ID_PREFIX + "[0-9a-f]{32}$");

    private final AiServiceClient aiServiceClient;

    /**
     * 轮询 Agent 运行结果
     *
     * @param runId 编排运行 ID
     * @return AI 运行结果
     */
    public AgentRunResult fetch(String runId) {
        if (Objects.isNull(runId) || !RUN_ID_PATTERN.matcher(runId).matches()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "runId 格式不合法：" + runId);
        }
        AgentRunResult result = aiServiceClient.getAgentRun(runId);
        if (Objects.isNull(result)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Agent 运行不存在：" + runId);
        }
        return result;
    }

    /**
     * AI 结果转视图对象
     *
     * @param runId  编排运行 ID
     * @param result AI 运行结果
     * @return 视图对象
     */
    public AgentRunResultVO toVO(String runId, AgentRunResult result) {
        return BeanCopyUtils.copy(result, AgentRunResultVO.class, (source, target) -> {
            target.setRunId(StringUtils.isNotNull(source.getRunId()) ? source.getRunId() : runId);
            target.setErrors(toErrorVOs(source));
            target.setMemoryCandidates(toMemoryCandidateVOs(source));
            target.setToolCalls(toToolCallVOs(source));
        });
    }

    /**
     * 错误列表转视图对象
     *
     * @param result AI 运行结果
     * @return 错误视图对象列表
     */
    private List<AgentRunResultVO.AgentRunErrorVO> toErrorVOs(AgentRunResult result) {
        if (Objects.isNull(result.getErrors())) {
            return null;
        }
        List<AgentRunError> errors = result.getErrors().stream()
                .filter(Objects::nonNull)
                .toList();
        return BeanCopyUtils.copyList(errors, AgentRunResultVO.AgentRunErrorVO.class);
    }

    /**
     * 记忆候选转视图对象
     *
     * @param result AI 运行结果
     * @return 记忆候选视图对象列表
     */
    private List<AgentRunResultVO.AgentMemoryCandidateVO> toMemoryCandidateVOs(AgentRunResult result) {
        if (Objects.isNull(result.getMemoryCandidates())) {
            return null;
        }
        List<AgentMemoryCandidate> candidates = result.getMemoryCandidates()
                .stream()
                .filter(Objects::nonNull)
                .toList();
        return BeanCopyUtils.copyList(candidates, AgentRunResultVO.AgentMemoryCandidateVO.class);
    }

    /**
     * 工具调用留痕转视图对象
     *
     * @param result AI 运行结果
     * @return 工具调用视图对象列表
     */
    private List<AgentRunResultVO.AgentToolCallVO> toToolCallVOs(AgentRunResult result) {
        if (Objects.isNull(result.getToolCalls())) {
            return null;
        }
        List<AgentToolCallTrace> traces = result.getToolCalls().stream()
                .filter(Objects::nonNull)
                .toList();
        return BeanCopyUtils.copyList(traces, AgentRunResultVO.AgentToolCallVO.class);
    }
}
