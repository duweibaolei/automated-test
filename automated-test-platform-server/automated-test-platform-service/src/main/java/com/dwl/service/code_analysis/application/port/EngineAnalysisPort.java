package com.dwl.service.code_analysis.application.port;

import com.dwl.service.code_analysis.application.port.dto.EngineAnalysisRequest;
import com.dwl.service.code_analysis.application.port.dto.EngineAnalysisResult;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 引擎分析端口
 * <p>
 * 应用层定义的出站端口，屏蔽底层实现 (C 引擎 gRPC 客户端，引擎不可用时回落本地启发式)
 * 应用层只依赖此接口，不感知 gRPC / HTTP 等传输细节
 *
 * @Author ByDWL
 */
@Schema(description = """
        引擎分析端口
        
        应用层定义的出站端口，屏蔽底层实现 (C 引擎 gRPC 客户端，引擎不可用时回落本地启发式)
        应用层只依赖此接口，不感知 gRPC / HTTP 等传输细节
        """)
public interface EngineAnalysisPort {

    /**
     * 执行变更分析
     *
     * @param request 分析请求
     * @return 分析结果
     */
    EngineAnalysisResult analyze(EngineAnalysisRequest request);
}
