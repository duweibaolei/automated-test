package com.dwl.common.enums.code_analysis;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 风险等级枚举
 *
 * @Author ByDWL
 */
@AllArgsConstructor
@Getter
@Schema(description = "风险等级枚举")
public enum RiskLevel implements CodedEnum {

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
     * 等级编码
     */
    private final String code;

    /**
     * 等级描述
     */
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 编码
     * @return RiskLevel 枚举，若未找到则为 null
     */
    public static RiskLevel fromCode(String code) {
        return CodedEnum.fromCode(RiskLevel.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(RiskLevel.class, code);
    }

}
