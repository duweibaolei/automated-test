package com.dwl.grpc.client.engine;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 引擎差异结果
 * <p>
 * gRPC 客户端返回的差异结果，不暴露 protobuf 生成类型
 *
 * @param code           引擎业务码
 * @param message        引擎消息
 * @param patchTruncated 补丁是否被截断
 * @param files          文件差异列表
 * @Author ByDWL
 */
@Schema(description = """
        引擎差异结果
        
        gRPC 客户端返回的差异结果，不暴露 protobuf 生成类型
        """)
public record EngineDiffResult(
        int code,
        String message,
        boolean patchTruncated,
        List<EngineFileDiff> files
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
