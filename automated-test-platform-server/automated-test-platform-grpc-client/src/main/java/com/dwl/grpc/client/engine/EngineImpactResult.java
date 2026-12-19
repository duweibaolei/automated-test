package com.dwl.grpc.client.engine;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 引擎影响分析结果
 * <p>
 * gRPC 客户端返回的影响分析结果，不暴露 protobuf 生成类型
 *
 * @param code    引擎业务码
 * @param message 引擎消息
 * @param impacts 影响范围列表
 * @Author ByDWL
 */
@Schema(description = """
        引擎影响分析结果
        
        gRPC 客户端返回的影响分析结果，不暴露 protobuf 生成类型
        """)
public record EngineImpactResult(
        int code,
        String message,
        List<EngineScopeImpact> impacts
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
