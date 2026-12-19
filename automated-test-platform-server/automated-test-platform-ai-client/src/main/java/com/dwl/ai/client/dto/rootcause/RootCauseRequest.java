package com.dwl.ai.client.dto.rootcause;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 根因分析请求
 * <p>
 * 对齐 AI 服务 app/models/root_cause/request.py
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        根因分析请求
        
        对齐 AI 服务 app/models/root_cause/request.py
        """)
public class RootCauseRequest {

    /**
     * 用例名称，AI 侧要求非空
     */
    @Schema(description = "用例名称，AI 侧要求非空")
    private String caseName;

    /**
     * 错误信息，AI 侧要求必填
     */
    @Schema(description = "错误信息，AI 侧要求必填")
    private String errorMessage;

    /**
     * 执行日志
     */
    @Schema(description = "执行日志")
    private String executionLog = "";
}
