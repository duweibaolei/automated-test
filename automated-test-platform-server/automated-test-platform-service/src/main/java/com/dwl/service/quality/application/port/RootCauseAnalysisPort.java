package com.dwl.service.quality.application.port;

import com.dwl.service.quality.application.port.dto.RootCauseAnalysisRequest;
import com.dwl.service.quality.application.port.dto.RootCauseAnalysisResult;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 根因分析端口
 * <p>
 * 由质量报表应用层声明，由基础设施层适配 AI 服务；失败时不降级、不伪造结果
 *
 * @Author ByDWL
 */
@Schema(description = """
        AI 根因分析端口
        
        由质量报表应用层声明，由基础设施层适配 AI 服务；失败时不降级、不伪造结果
        """)
public interface RootCauseAnalysisPort {

    /**
     * 执行根因分析
     *
     * @param request 根因分析请求
     * @return 根因分析结果
     */
    RootCauseAnalysisResult analyze(RootCauseAnalysisRequest request);
}
