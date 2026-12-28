package com.dwl.service.code_analysis.infrastructure.ai;

import com.dwl.ai.client.AiServiceClient;
import com.dwl.ai.client.dto.summary.ChangeSummaryResult;
import com.dwl.ai.client.dto.summary.SummaryRequest;
import com.dwl.common.enums.ai.client.AiResultSource;
import com.dwl.common.exception.ai.client.AiServiceException;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.service.code_analysis.application.port.AiChangeSummaryPort;
import com.dwl.service.code_analysis.application.port.dto.AiChangeSummaryRequest;
import com.dwl.service.code_analysis.application.port.dto.AiChangeSummaryResult;
import com.dwl.service.ai.AiContextAssembler;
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

    /** 协作依赖：{@link AiContextAssembler} */
    private final AiContextAssembler aiContextAssembler;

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
            AiContextAssembler.AiContext context = aiContextAssembler.assemble(buildQuery(source), "摘要生成");
            target.setKnowledgeContext(context.knowledgeContext());
            target.setMemoryContext(context.memoryContext());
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