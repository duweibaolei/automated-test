package com.dwl.service.test_management.infrastructure.ai;

import com.dwl.ai.client.AiServiceClient;
import com.dwl.ai.client.dto.casegen.CaseGenerationRequest;
import com.dwl.ai.client.dto.casegen.CaseGenerationResult;
import com.dwl.ai.client.dto.casegen.GeneratedTestCase;
import com.dwl.ai.client.dto.casegen.TestStep;
import com.dwl.ai.client.dto.knowledge.KnowledgeContextItem;
import com.dwl.ai.client.dto.memory.MemoryContextItem;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.ai.client.AiLlmStatus;
import com.dwl.common.enums.ai.client.AiResultSource;
import com.dwl.common.exception.ai.client.AiServiceException;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.agent.port.AgentMemoryRecallPort;
import com.dwl.model.domain.agent.port.AgentMemorySnippet;
import com.dwl.model.domain.knowledge.port.KnowledgeSearchPort;
import com.dwl.model.domain.knowledge.port.KnowledgeSnippet;
import com.dwl.service.test_management.application.port.AiCaseGenerationPort;
import com.dwl.service.test_management.application.port.dto.AiCaseGenerationRequest;
import com.dwl.service.test_management.application.port.dto.AiCaseGenerationResult;
import com.dwl.service.test_management.application.port.dto.AiGeneratedCaseDraft;
import com.dwl.service.test_management.application.port.dto.AiGeneratedStep;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.ai.AiServiceConstant.CALL_FAILED_MESSAGE_PREFIX;
import static com.dwl.common.util.text.TextUtils.nullToEmpty;

/**
 * AI 服务用例生成实现
 * <p>
 * 通过 {@link AiServiceClient} 调用 AI 用例生成接口，把契约翻译为应用层结果；
 * AI 服务不可达、超时或返回空用例时返回 generated=false 与错误码，不伪造用例
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        AI 服务用例生成实现
        
        通过 AiServiceClient 调用 AI 用例生成接口，把契约翻译为应用层结果；AI 服务不可达、超时或返回空用例时返回 generated=false 与错误码，不伪造用例
        """)
public class AiServiceCaseGenerationAdapter implements AiCaseGenerationPort {

    /** 协作依赖：{@link AiServiceClient} */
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
     * 生成用例草稿
     *
     * @param request 生成请求
     * @return 草稿或失败原因
     */
    @Override
    public AiCaseGenerationResult generate(AiCaseGenerationRequest request) {
        try {
            CaseGenerationResult result = aiServiceClient.generateTestCases(toAiRequest(request));
            if (Objects.isNull(result) || Objects.isNull(result.getTestCases()) || result.getTestCases().isEmpty()) {
                return failure(ErrorCode.AI_SERVICE_RESPONSE_INVALID, "AI 服务未返回有效用例");
            }
            List<AiGeneratedCaseDraft> drafts = result.getTestCases().stream()
                    .filter(Objects::nonNull)
                    .map(this::toDraft)
                    .filter(draft -> Objects.nonNull(draft.getName()) && !draft.getName().isBlank())
                    .toList();
            if (drafts.isEmpty()) {
                return failure(ErrorCode.AI_SERVICE_RESPONSE_INVALID, "AI 服务未返回有效用例");
            }
            log.info("AI 用例生成完成：source={}，llmStatus={}，cases={}",
                    result.getSource(), result.getLlmStatus(), drafts.size());
            return AiCaseGenerationResult.builder()
                    .generated(true)
                    .source(resolveSource(result.getSource()))
                    .llmStatus(resolveLlmStatus(result.getLlmStatus()))
                    .testCases(drafts)
                    .build();
        } catch (AiServiceException exception) {
            log.warn("AI 用例生成失败：code={}，reason={}",
                    exception.getErrorCode().getCode(), exception.getMessage());
            return failure(exception.getErrorCode(),
                    CALL_FAILED_MESSAGE_PREFIX + exception.getErrorCode().getCode());
        }
    }

    /**
     * 组装 AI 服务请求
     *
     * @param request 应用层请求
     * @return AI 服务请求
     */
    private CaseGenerationRequest toAiRequest(AiCaseGenerationRequest request) {
        return BeanCopyUtils.copy(request, CaseGenerationRequest.class, (source, target) -> {
            target.setRequirement(nullToEmpty(source.getRequirement()));
            target.setKnowledgeContext(searchContext(buildQuery(source)));
            target.setMemoryContext(searchMemoryContext(buildQuery(source)));
        });
    }

    /**
     * 派生检索查询：页面描述与需求描述拼接
     *
     * @param request 用例生成请求
     * @return 查询文本，无可用文本时为空串
     */
    private String buildQuery(AiCaseGenerationRequest request) {
        String description = nullToEmpty(request.getPageDescription()).trim();
        String requirement = nullToEmpty(request.getRequirement()).trim();
        return (description + " " + requirement).trim();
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
            log.warn("用例生成的知识检索失败，将在无上下文情况下继续：{}",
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
            log.warn("用例生成的记忆召回失败，将在无记忆上下文情况下继续：{}",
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
     * 转换单条用例
     *
     * @param testCase AI 服务用例
     * @return 应用层草稿
     */
    private AiGeneratedCaseDraft toDraft(GeneratedTestCase testCase) {
        List<AiGeneratedStep> steps = Objects.isNull(testCase.getSteps()) ? List.of() : testCase.getSteps().stream()
                .filter(Objects::nonNull)
                .map(this::toStep)
                .toList();
        return AiGeneratedCaseDraft.builder()
                .name(testCase.getName())
                .steps(steps)
                .assertions(Objects.isNull(testCase.getAssertions()) ? List.of() : testCase.getAssertions())
                .build();
    }

    /**
     * 转换单步
     *
     * @param step AI 服务步骤
     * @return 应用层步骤
     */
    private AiGeneratedStep toStep(TestStep step) {
        return AiGeneratedStep.builder()
                .action(step.getAction())
                .target(step.getTarget())
                .value(nullToEmpty(step.getValue()))
                .build();
    }

    /**
     * 构造失败结果
     *
     * @param code   错误码
     * @param reason 失败原因
     * @return 失败结果
     */
    private AiCaseGenerationResult failure(ErrorCode code, String reason) {
        return AiCaseGenerationResult.builder()
                .generated(false)
                .failureCode(code)
                .failureReason(reason)
                .testCases(List.of())
                .build();
    }

    private String resolveSource(AiResultSource source) {
        return Objects.isNull(source) ? AiResultSource.HEURISTIC.getCode() : source.getCode();
    }

    private String resolveLlmStatus(AiLlmStatus status) {
        return Objects.isNull(status) ? AiLlmStatus.DISABLED.getCode() : status.getCode();
    }
}