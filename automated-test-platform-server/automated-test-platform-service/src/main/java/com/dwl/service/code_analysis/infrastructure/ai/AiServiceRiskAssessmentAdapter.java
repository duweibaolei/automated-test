package com.dwl.service.code_analysis.infrastructure.ai;

import com.dwl.ai.client.AiServiceClient;
import com.dwl.ai.client.dto.knowledge.KnowledgeContextItem;
import com.dwl.ai.client.dto.memory.MemoryContextItem;
import com.dwl.ai.client.dto.risk.RiskAssessmentRequest;
import com.dwl.ai.client.dto.risk.RiskAssessmentResult;
import com.dwl.ai.client.dto.risk.RiskFactor;
import com.dwl.common.enums.ai.client.AiResultSource;
import com.dwl.common.exception.ai.client.AiServiceException;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.agent.port.AgentMemoryRecallPort;
import com.dwl.model.domain.agent.port.AgentMemorySnippet;
import com.dwl.model.domain.knowledge.port.KnowledgeSearchPort;
import com.dwl.model.domain.knowledge.port.KnowledgeSnippet;
import com.dwl.service.code_analysis.application.port.AiRiskAssessmentPort;
import com.dwl.service.code_analysis.application.port.dto.AiRiskAssessmentRequest;
import com.dwl.service.code_analysis.application.port.dto.AiRiskAssessmentResult;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static com.dwl.common.util.text.TextUtils.nullToEmpty;

/**
 * AI 服务风险评估实现
 * <p>
 * 通过 {@link AiServiceClient} 调用 AI 服务风险评估接口，把 AI 契约的结果翻译为应用层草稿
 * AI 不可用、被禁用或返回异常时返回空值并记录告警，由调用方保持启发式结果；
 * 不吞掉业务码语义，也不伪造 LLM 结果
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        AI 服务风险评估实现
        
        通过 AiServiceClient 调用 AI 服务风险评估接口，把 AI 契约的结果翻译为应用层草稿AI 不可用、被禁用或返回异常时返回空值并记录告警，由调用方保持启发式结果；不吞掉业务码语义，也不伪造 LLM 结果
        """)
public class AiServiceRiskAssessmentAdapter implements AiRiskAssessmentPort {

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
     */
    private final AgentMemoryRecallPort agentMemoryRecallPort;

    /**
     * 执行 AI 风险评估
     *
     * @param request 风险评估请求
     * @return 风险评估结果，AI 不可用或返回异常时为空
     */
    @Override
    public Optional<AiRiskAssessmentResult> assess(AiRiskAssessmentRequest request) {
        if (Objects.isNull(request.getChangedFiles()) || request.getChangedFiles().isEmpty()) {
            log.info("跳过 AI 风险评估：没有可用的变更文件路径，保留启发式结果");
            return Optional.empty();
        }
        try {
            RiskAssessmentResult result = aiServiceClient.assessRisk(toAiRequest(request));
            if (Objects.isNull(result) || Objects.isNull(result.getRiskLevel())) {
                log.warn("AI 风险评估未返回风险等级，保留启发式结果");
                return Optional.empty();
            }
            AiRiskAssessmentResult assessment = AiRiskAssessmentResult.builder()
                    .riskLevel(result.getRiskLevel().getCode())
                    .source(resolveSource(result.getSource()))
                    .riskFactors(toFactorItems(result.getRiskFactors()))
                    .build();
            log.info("AI 风险评估完成：source={}，riskLevel={}，factors={}",
                    assessment.getSource(), assessment.getRiskLevel(),
                    assessment.getRiskFactors().size());
            return Optional.of(assessment);
        } catch (AiServiceException exception) {
            log.warn("AI 风险评估失败，保留启发式结果：code={}，reason={}",
                    exception.getErrorCode().getCode(), exception.getMessage());
            return Optional.empty();
        }
    }

    /**
     * 组装 AI 服务请求
     *
     * @param request 应用层请求
     * @return AI 服务请求
     */
    private RiskAssessmentRequest toAiRequest(AiRiskAssessmentRequest request) {
        return BeanCopyUtils.copy(request, RiskAssessmentRequest.class, (source, target) -> {
            target.setChangeDescription(nullToEmpty(source.getChangeDescription()));
            target.setKnowledgeContext(searchContext(buildQuery(source)));
            target.setMemoryContext(searchMemoryContext(buildQuery(source)));
        });
    }

    /**
     * 派生检索查询：优先变更描述，为空时拼接变更文件路径
     *
     * @param request 风险评估请求
     * @return 查询文本，无可用文本时为空串
     */
    private String buildQuery(AiRiskAssessmentRequest request) {
        String description = request.getChangeDescription();
        if (StringUtils.isNotNull(description)) {
            return description.trim();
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
            log.warn("风险评估的知识检索失败，将在无上下文情况下继续：{}",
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
            log.warn("风险评估的记忆召回失败，将在无记忆上下文情况下继续：{}",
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
     * 映射风险因素
     *
     * @param factors AI 服务风险因素
     * @return 应用层风险因素
     */
    private List<AiRiskAssessmentResult.RiskFactorItem> toFactorItems(List<RiskFactor> factors) {
        List<AiRiskAssessmentResult.RiskFactorItem> items = new ArrayList<>();
        if (Objects.isNull(factors)) {
            return items;
        }
        for (RiskFactor factor : factors) {
            if (Objects.isNull(factor) || Objects.isNull(factor.getFactor())) {
                continue;
            }
            items.add(AiRiskAssessmentResult.RiskFactorItem.builder()
                    .name(factor.getFactor())
                    .value(factor.getValue())
                    .build());
        }
        return items;
    }
}