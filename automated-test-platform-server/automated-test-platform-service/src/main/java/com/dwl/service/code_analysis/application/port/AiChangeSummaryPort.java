package com.dwl.service.code_analysis.application.port;

import com.dwl.service.code_analysis.application.port.dto.AiChangeSummaryRequest;
import com.dwl.service.code_analysis.application.port.dto.AiChangeSummaryResult;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 变更摘要端口
 * <p>
 * 应用层定义的出站端口，屏蔽 AI 服务的 HTTP 细节；实现必须把调用失败翻译为
 * generated=false 的结果并给出原因，不得向上抛出 AI 异常
 *
 * @Author ByDWL
 */
@Schema(description = """
        AI 变更摘要端口
        
        应用层定义的出站端口，屏蔽 AI 服务的 HTTP 细节；实现必须把调用失败翻译为
        generated=false 的结果并给出原因，不得向上抛出 AI 异常
        """)
public interface AiChangeSummaryPort {

    /**
     * 生成 AI 变更摘要
     *
     * @param request 摘要请求
     * @return 摘要结果或降级原因
     */
    AiChangeSummaryResult generate(AiChangeSummaryRequest request);

}
