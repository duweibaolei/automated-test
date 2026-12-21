package com.dwl.common.enums.agent;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 记忆类型枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "记忆类型枚举")
public enum MemoryType implements CodedEnum {

    /**
     * 模式
     */
    PATTERN("pattern", "模式"),

    /**
     * 偏好
     */
    PREFERENCE("preference", "偏好"),

    /**
     * 反馈
     */
    FEEDBACK("feedback", "反馈"),

    /**
     * 风险评估
     */
    RISK_ASSESSMENT("risk_assessment", "风险评估"),

    /**
     * 根因分析
     */
    ROOT_CAUSE("root_cause", "根因分析");

    /**
     * 类型编码
     */
    private final String code;

    /**
     * 描述
     */
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 编码
     * @return MemoryType 枚举，若未找到则为 null
     */
    public static MemoryType fromCode(String code) {
        return CodedEnum.fromCode(MemoryType.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(MemoryType.class, code);
    }

}