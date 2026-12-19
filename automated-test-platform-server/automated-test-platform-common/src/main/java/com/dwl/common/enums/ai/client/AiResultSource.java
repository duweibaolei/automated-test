package com.dwl.common.enums.ai.client;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * AI 结果来源
 * <p>
 * 对齐 AI 服务 app/models/enums/result_source.py: llm 表示真实模型结果，heuristic 表示规则兜底
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        AI 结果来源
        
        对齐 AI 服务 app/models/enums/result_source.py: llm 表示真实模型结果，heuristic 表示规则兜底
        """)
public enum AiResultSource {

    /**
     * 真实 LLM 结果
     */
    LLM("llm", "真实 LLM"),

    /**
     * 启发式兜底结果
     */
    HEURISTIC("heuristic", "启发式兜底");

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
     * @return 结果来源
     */
    @JsonCreator
    public static AiResultSource of(String code) {
        for (AiResultSource value : values()) {
            if (value.code.equalsIgnoreCase(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("未知 AI 结果来源：" + code);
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
