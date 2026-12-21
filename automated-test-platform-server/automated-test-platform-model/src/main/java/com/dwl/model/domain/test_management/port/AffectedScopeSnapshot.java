package com.dwl.model.domain.test_management.port;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;

/**
 * 影响范围快照
 * <p>
 * 测试管理域从代码分析域读取的最小影响范围信息，只包含重建链路节点需要的字段，
 * 避免测试管理域直接依赖代码分析域的实体与仓储。
 *
 * @param scopeType 范围类型
 * @param scopeName 范围名称
 * @param scopePath 范围路径或标识
 * @Author ByDWL
 */
@Schema(description = """
        影响范围快照
        
        测试管理域从代码分析域读取的最小影响范围信息，只包含重建链路节点需要的字段，
        避免测试管理域直接依赖代码分析域的实体与仓储。
        """)
public record AffectedScopeSnapshot(
        @Schema(description = "范围类型") String scopeType,
        @Schema(description = "范围名称") String scopeName,
        @Schema(description = "范围路径或标识") String scopePath
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
