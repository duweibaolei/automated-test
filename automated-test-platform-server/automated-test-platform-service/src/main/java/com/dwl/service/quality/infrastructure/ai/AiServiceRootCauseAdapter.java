package com.dwl.service.quality.infrastructure.ai;

import com.dwl.ai.client.AiServiceClient;
import com.dwl.ai.client.dto.rootcause.RootCauseRequest;
import com.dwl.ai.client.dto.rootcause.RootCauseResult;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.exception.ai.client.AiServiceException;
import com.dwl.common.util.StringUtils;
import com.dwl.service.quality.application.port.RootCauseAnalysisPort;
import com.dwl.service.quality.application.port.dto.RootCauseAnalysisRequest;
import com.dwl.service.quality.application.port.dto.RootCauseAnalysisResult;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

import static com.dwl.common.util.text.TextUtils.nullToEmpty;

/**
 * AI 服务根因分析实现
 * <p>
 * 通过 {@link AiServiceClient} 调用 AI 服务根因分析接口；AI 不可用或超时由 {@link
 * AiServiceException} 原样抛出并保留 5002/5003/5004 语义，
 * 结果缺失可能原因时按 5004 处理，不降级也不伪造 LLM 结果
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        AI 服务根因分析实现
        
        通过 AiServiceClient 调用 AI 服务根因分析接口；AI 不可用或超时由 AiServiceException 原样抛出并保留 5002/5003/5004 语义，结果缺失可能原因时按 5004 处理，不降级也不伪造 LLM 结果
        """)
public class AiServiceRootCauseAdapter implements RootCauseAnalysisPort {

    /**
     * AI 服务客户端
     *
     */
    private final AiServiceClient aiServiceClient;

    /**
     * 执行根因分析
     *
     * @param request 根因分析请求
     * @return 根因分析结果
     */
    @Override
    public RootCauseAnalysisResult analyze(RootCauseAnalysisRequest request) {
        RootCauseResult result = aiServiceClient.analyzeRootCause(toAiRequest(request));
        if (Objects.isNull(result) || !StringUtils.isNotNull(result.getRootCause())) {
            log.warn("AI 根因分析未返回根因：执行任务 taskId={}", request.taskId());
            throw new BusinessException(ErrorCode.AI_SERVICE_RESPONSE_INVALID);
        }
        log.info("AI 根因分析已完成：taskId={}，confidence={}",
                request.taskId(), result.getConfidence());
        return new RootCauseAnalysisResult(result.getRootCause(), result.getConfidence(),
                result.getSuggestions());
    }

    /**
     * 组装 AI 服务请求
     *
     * @param request 应用层请求
     * @return AI 服务请求
     */
    private RootCauseRequest toAiRequest(RootCauseAnalysisRequest request) {
        RootCauseRequest aiRequest = new RootCauseRequest();
        aiRequest.setCaseName(nullToEmpty(request.caseName()));
        aiRequest.setErrorMessage(nullToEmpty(request.errorMessage()));
        aiRequest.setExecutionLog(nullToEmpty(request.executionLog()));
        return aiRequest;
    }
}
