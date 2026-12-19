package com.dwl.common.enums.agent;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Agent 记忆来源类型枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "Agent 记忆来源类型枚举")
public enum AgentMemorySourceType implements CodedEnum {

    /**
     * 风险分析
     */
    RISK_ANALYSIS("risk_analysis", "风险分析"),

    /**
     * 变更摘要
     */
    SUMMARY("summary", "变更摘要"),

    /**
     * 根因分析
     */
    ROOT_CAUSE("root_cause", "根因分析"),

    /**
     * 用例生成
     */
    CASE_GENERATION("case_generation", "用例生成"),

    /**
     * 手动标记
     */
    MANUAL_MARK("manual_mark", "手动标记");

    /**
     * 来源编码
     */
    private final String code;

    /**
     * 来源描述
     */
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 编码
     * @return AgentMemorySourceType 枚举，若未找到则为 null
     */
    public static AgentMemorySourceType fromCode(String code) {
        return CodedEnum.fromCode(AgentMemorySourceType.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(AgentMemorySourceType.class, code);
    }

}
