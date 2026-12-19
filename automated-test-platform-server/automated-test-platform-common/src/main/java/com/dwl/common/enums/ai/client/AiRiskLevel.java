package com.dwl.common.enums.ai.client;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * AI 风险等级
 * <p>
 * 对齐 AI 服务 app/models/enums/risk_level.py 的取值 high/medium/low
 * 与 common 模块的 RiskLevel 保持独立：后者以枚举名参与既有序列化契约，此处按 AI 契约输出小写编码
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        AI 风险等级
        
        对齐 AI 服务 app/models/enums/risk_level.py 的取值 high/medium/low
        与 common 模块的 RiskLevel 保持独立：后者以枚举名参与既有序列化契约，此处按 AI 契约输出小写编码
        """)
public enum AiRiskLevel {

    /**
     * 高风险
     */
    HIGH("high", "高风险"),

    /**
     * 中风险
     */
    MEDIUM("medium", "中风险"),

    /**
     * 低风险
     */
    LOW("low", "低风险");

    /**
     * AI 契约编码
     */
    private final String code;

    /**
     * 中文描述
     */
    private final String description;

    /**
     * 按 AI 契约编码解析
     *
     * @param code 契约编码
     * @return 风险等级
     */
    @JsonCreator
    public static AiRiskLevel of(String code) {
        for (AiRiskLevel value : values()) {
            if (value.code.equalsIgnoreCase(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("未知 AI 风险等级：" + code);
    }

    /**
     * 输出 AI 契约编码
     *
     * @return 编码
     */
    @JsonValue
    public String getCode() {
        return code;
    }
}
