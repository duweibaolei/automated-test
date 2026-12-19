package com.dwl.common.constant.code_analysis;

import io.swagger.v3.oas.annotations.media.Schema;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 引擎 RPC 常量
 * <p>
 * 统一维护 C 引擎 gRPC 方法名与业务响应码，跨语言契约保持不变。
 *
 * @Author ByDWL
 */
@Schema(description = """
        引擎 RPC 常量
        
        统一维护 C 引擎 gRPC 方法名与业务响应码，跨语言契约保持不变。
        """)
public final class EngineRpcConstant {

    /**
     * 引擎成功业务码
     */
    public static final int CODE_OK = 200;
    /**
     * 引擎请求实体无法处理业务码
     */
    public static final int CODE_UNPROCESSABLE = 422;
    /**
     * 引擎能力未实现业务码
     */
    public static final int CODE_UNIMPLEMENTED = 501;
    /**
     * 计算差异 RPC 名称
     */
    public static final String COMPUTE_DIFF = "ComputeDiff";
    /**
     * 分析影响范围 RPC 名称
     */
    public static final String ANALYZE_IMPACT = "AnalyzeImpact";
    /**
     * 枚举远端分支 RPC 名称
     */
    public static final String LIST_BRANCHES = "ListBranches";
    /**
     * 健康检查 RPC 名称
     */
    public static final String HEALTH_CHECK = "HealthCheck";

    private EngineRpcConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
