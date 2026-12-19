package com.dwl.service.test_management.application.port;

import com.dwl.service.test_management.application.port.dto.AiCaseGenerationRequest;
import com.dwl.service.test_management.application.port.dto.AiCaseGenerationResult;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 用例生成端口
 * <p>
 * 应用层定义的出站端口，屏蔽 AI 服务 HTTP 细节；实现必须把调用失败翻译为
 * generated=false 的结果并给出错误码与原因，不向上抛出 AI 异常
 *
 * @Author ByDWL
 */
@Schema(description = """
        AI 用例生成端口
        
        应用层定义的出站端口，屏蔽 AI 服务 HTTP 细节；实现必须把调用失败翻译为
        generated=false 的结果并给出错误码与原因，不向上抛出 AI 异常
        """)
public interface AiCaseGenerationPort {

    /**
     * 生成用例草稿
     *
     * @param request 生成请求
     * @return 草稿或失败原因
     */
    AiCaseGenerationResult generate(AiCaseGenerationRequest request);

}
