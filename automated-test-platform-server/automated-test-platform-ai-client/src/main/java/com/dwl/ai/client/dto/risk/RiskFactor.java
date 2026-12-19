package com.dwl.ai.client.dto.risk;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 风险因素
 * <p>
 * 对齐 AI 服务 app/models/risk/risk_factor.py
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        风险因素
        
        对齐 AI 服务 app/models/risk/risk_factor.py
        """)
public class RiskFactor {

    /**
     * 因素名称
     */
    @Schema(description = "因素名称")
    private String factor;

    /**
     * 因素取值
     */
    @Schema(description = "因素取值")
    private String value;
}
