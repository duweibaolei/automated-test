package com.dwl.service.code_analysis.infrastructure.ai;

import com.dwl.ai.client.AiServiceClient;
import com.dwl.ai.client.dto.knowledge.KnowledgeContextItem;
import com.dwl.ai.client.dto.memory.MemoryContextItem;
import com.dwl.ai.client.dto.summary.ChangeSummaryResult;
import com.dwl.ai.client.dto.summary.SummaryRequest;
import com.dwl.common.enums.ai.client.AiResultSource;
import com.dwl.common.exception.ai.client.AiServiceException;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.agent.port.AgentMemoryRecallPort;
import com.dwl.model.domain.agent.port.AgentMemorySnippet;
import com.dwl.model.domain.knowledge.port.KnowledgeSearchPort;
import com.dwl.model.domain.knowledge.port.KnowledgeSnippet;
import com.dwl.service.code_analysis.application.port.AiChangeSummaryPort;
import com.dwl.service.code_analysis.application.port.dto.AiChangeSummaryRequest;
import com.dwl.service.code_analysis.application.port.dto.AiChangeSummaryResult;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.ai.AiServiceConstant.CALL_FAILED_MESSAGE_PREFIX;
import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.CHANGE_SUMMARY_EMPTY_AI_RESULT_LOG;
import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.CHANGE_SUMMARY_MISSING_PATHS_LOG;
import static com.dwl.common.util.text.TextUtils.nullToEmpty;

/**
 * AI 服务变更摘要实现
 * <p>
 * 通过 {@link AiServiceClient} 调用 AI 服务摘要接口，把 AI 契约翻译为应用层结果；
 * AI 不可用、超时或返回空摘要时返回 generated=false 并附带原因，由调用方标记降级，
 * 不抛出 AI 异常，也不伪造摘要
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        AI 服务变更摘要实现
        
        通过 AiServiceClient 调用 AI 服务摘要接口，把 AI 契约翻译为应用层结果；AI 不可用、超时或返回空摘要时返回 generated=false 并附带原因，由调用方标记降级，不抛出 AI 异常，也不伪造摘要
        """)
public class AiServiceChangeSummaryAdapter implements AiChangeSummaryPort {

    /**
     * AI 服务客户端
     *
     */
    private final AiServiceClient aiServiceClient;

    /**
     * 知识检索端口
     *
     */
    private final KnowledgeSearchPort knowledgeSearchPort;

    /**
     * 记忆召回端口
     *
     */
    private final AgentMemoryRecallPort agentMemoryRecallPort;

    /**
     * 生成 AI 变更摘要
     *
     * @param request 摘要请求
     * @return 摘要结果或降级原因
     */
    @Override
    public AiChangeSummaryResult generate(AiChangeSummaryRequest request) {
        if (Objects.isNull(request.getChangedFiles()) || request.getChangedFiles().isEmpty()) {
            return unavailable(CHANGE_SUMMARY_MISSING_PATHS_LOG);
        }
        try {
            ChangeSummaryResult result = aiServiceClient.summarize(toAiRequest(request));
            if (Objects.isNull(result) || Objects.isNull(result.getSummary()) || result.getSummary().isBlank()) {
                return unavailable(CHANGE_SUMMARY_EMPTY_AI_RESULT_LOG);
            }
            AiChangeSummaryResult summary = AiChangeSummaryResult.builder()
                    .generated(true)
                    .summary(result.getSummary())
                    .testSuggestions(result.getTestSuggestions())
                    .source(resolveSource(result.getSource()))
                    .build();
            log.info("AI 变更摘要生成完成：source={}，summaryLength={}，suggestions={}",
                    summary.getSource(), summary.getSummary().length(),
                    Objects.isNull(summary.getTestSuggestions()) ? 0 : summary.getTestSuggestions().size());
            return summary;
        } catch (AiServiceException exception) {
            log.warn("AI 变更摘要生成失败：code={}，reason={}",
                    exception.getErrorCode().getCode(), exception.getMessage());
            return unavailable(CALL_FAILED_MESSAGE_PREFIX + exception.getErrorCode().getCode());
        }
    }

    /**
     * 组装 AI 服务请求
     *
     * @param request 应用层请求
     * @return AI 服务请求
     */
    private SummaryRequest toAiRequest(AiChangeSummaryRequest request) {
        return BeanCopyUtils.copy(request, SummaryRequest.class, (source, target) -> {
            target.setDiffContent(nullToEmpty(source.getDiffContent()));
            target.setKnowledgeContext(searchContext(buildQuery(source)));
            target.setMemoryContext(searchMemoryContext(buildQuery(source)));
        });
    }

    /**
     * 派生检索查询：优先差异内容前 500 字，为空时拼接变更文件路径
     *
     * @param request 摘要请求
     * @return 查询文本，无可用文本时为空串
     */
    private String buildQuery(AiChangeSummaryRequest request) {
        String diff = request.getDiffContent();
        if (StringUtils.isNotNull(diff)) {
            String trimmed = diff.trim();
            return trimmed.length() > 500 ? trimmed.substring(0, 500) : trimmed;
        }
        return Objects.isNull(request.getChangedFiles()) ? "" : String.join(" ", request.getChangedFiles());
    }

    /**
     * 检索知识上下文，失败时降级为空列表
     *
     * @param query 查询文本
     * @return 知识上下文
     */
    private List<KnowledgeContextItem> searchContext(String query) {
        if (!StringUtils.isNotNull(query)) {
            return List.of();
        }
        try {
            return knowledgeSearchPort.search(null, query, 0).stream()
                    .filter(Objects::nonNull)
                    .map(this::toContextItem)
                    .toList();
        } catch (RuntimeException exception) {
            log.warn("摘要生成的知识检索失败，将在无上下文情况下继续：{}",
                    exception.getMessage());
            return List.of();
        }
    }

    /**
     * 命中片段转知识上下文
     *
     * @param snippet 命中片段
     * @return 知识上下文项
     */
    private KnowledgeContextItem toContextItem(KnowledgeSnippet snippet) {
        return BeanCopyUtils.copy(snippet, KnowledgeContextItem.class);
    }

    /**
     * 召回记忆上下文，失败时降级为空列表
     *
     * @param query 查询文本
     * @return 记忆上下文
     */
    private List<MemoryContextItem> searchMemoryContext(String query) {
        if (!StringUtils.isNotNull(query)) {
            return List.of();
        }
        try {
            return agentMemoryRecallPort.recall(query, 0).stream()
                    .filter(Objects::nonNull)
                    .map(this::toMemoryContextItem)
                    .toList();
        } catch (RuntimeException exception) {
            log.warn("摘要生成的记忆召回失败，将在无记忆上下文情况下继续：{}",
                    exception.getMessage());
            return List.of();
        }
    }

    /**
     * 记忆片段转记忆上下文
     *
     * @param snippet 记忆片段
     * @return 记忆上下文项
     */
    private MemoryContextItem toMemoryContextItem(AgentMemorySnippet snippet) {
        return BeanCopyUtils.copy(snippet, MemoryContextItem.class);
    }

    /**
     * 映射结果来源，缺失时按启发式处理
     *
     * @param source AI 服务返回的来源
     * @return 来源编码
     */
    private String resolveSource(AiResultSource source) {
        return Objects.isNull(source) ? AiResultSource.HEURISTIC.getCode() : source.getCode();
    }

    /**
     * 构造不可用结果
     *
     * @param reason 不可用原因
     * @return 不可用结果
     */
    private AiChangeSummaryResult unavailable(String reason) {
        return AiChangeSummaryResult.builder()
                .generated(false)
                .testSuggestions(List.of())
                .failureReason(reason)
                .build();
    }
}