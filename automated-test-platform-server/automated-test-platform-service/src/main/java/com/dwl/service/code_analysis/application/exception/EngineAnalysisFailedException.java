package com.dwl.service.code_analysis.application.exception;

import io.swagger.v3.oas.annotations.media.Schema;

import lombok.Getter;

import java.io.Serial;

/**
 * 引擎分析失败异常
 * <p>
 * 应用层异常，表示引擎明确返回业务失败（非 200 且非 501），分析必须以失败状态落库；
 * 与传输层不可用分开，不参与 fallback 降级，避免把业务失败当成空差异或空影响范围
 *
 * @Author ByDWL
 */
@Getter
@Schema(description = """
        引擎分析失败异常
        
        应用层异常，表示引擎明确返回业务失败（非 200 且非 501），分析必须以失败状态落库；与传输层不可用分开，不参与 fallback 降级，避免把业务失败当成空差异或空影响范围
        """)
public class EngineAnalysisFailedException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 引擎业务码
     *
     */
    private final int engineCode;

    /**
     * 构造引擎分析失败异常
     *
     * @param stage      失败的 RPC 阶段
     * @param engineCode 引擎业务码
     * @param message    引擎消息
     */
    public EngineAnalysisFailedException(String stage, int engineCode, String message) {
        super("引擎 " + stage + " 调用失败：code=" + engineCode + "，message=" + message);
        this.engineCode = engineCode;
    }
}
