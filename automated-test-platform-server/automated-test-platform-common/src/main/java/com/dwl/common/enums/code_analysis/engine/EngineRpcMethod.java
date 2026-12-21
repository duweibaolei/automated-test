package com.dwl.common.enums.code_analysis.engine;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 引擎 RPC 方法枚举
 * <p>
 * 统一维护 C 引擎 gRPC 方法名称与业务含义，跨语言契约保持不变。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        引擎 RPC 方法枚举
        
        统一维护 C 引擎 gRPC 方法名称与业务含义，跨语言契约保持不变。
        """)
public enum EngineRpcMethod implements CodedEnum {

    /**
     * 计算差异
     */
    COMPUTE_DIFF("ComputeDiff", "计算差异"),
    /**
     * 分析影响范围
     */
    ANALYZE_IMPACT("AnalyzeImpact", "分析影响范围"),
    /**
     * 枚举远端分支
     */
    LIST_BRANCHES("ListBranches", "枚举远端分支"),
    /**
     * 健康检查
     */
    HEALTH_CHECK("HealthCheck", "健康检查");

    /**
     * RPC 方法名称
     */
    @Schema(description = "RPC 方法名称")
    private final String code;

    /**
     * 方法业务描述
     */
    @Schema(description = "方法业务描述")
    private final String description;

    /**
     * 根据方法名称获取枚举
     *
     * @param code RPC 方法名称
     * @return 匹配的枚举，未找到则为 null
     */
    public static EngineRpcMethod fromCode(String code) {
        return CodedEnum.fromCode(EngineRpcMethod.class, code);
    }

    /**
     * 检查方法名称是否存在
     *
     * @param code RPC 方法名称
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(EngineRpcMethod.class, code);
    }
}
