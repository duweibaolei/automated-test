package com.dwl.grpc.client.engine;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 引擎影响范围条目
 * <p>
 * 引擎返回的单个影响范围，不暴露 protobuf 生成类型
 *
 * @param scopeType    范围类型
 * @param scopeName    范围名称
 * @param scopePath    范围路径
 * @param relatedFiles 关联文件路径列表
 * @param impactKind   影响类型
 * @param evidence     影响依据
 * @Author ByDWL
 */
@Schema(description = """
        引擎影响范围条目
        
        引擎返回的单个影响范围，不暴露 protobuf 生成类型
        """)
public record EngineScopeImpact(
        String scopeType,
        String scopeName,
        String scopePath,
        List<String> relatedFiles,
        String impactKind,
        String evidence
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
