package com.dwl.common.enums.quality;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 缺陷严重等级枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "缺陷严重等级枚举")
public enum DefectSeverity implements CodedEnum {

    /**
     * 致命
     */
    CRITICAL("critical", "致命"),

    /**
     * 严重
     */
    MAJOR("major", "严重"),

    /**
     * 一般
     */
    MINOR("minor", "一般"),

    /**
     * 轻微
     */
    TRIVIAL("trivial", "轻微");

    /**
     * 等级编码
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
     * @return DefectSeverity 枚举，若未找到则为 null
     */
    public static DefectSeverity fromCode(String code) {
        return CodedEnum.fromCode(DefectSeverity.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(DefectSeverity.class, code);
    }

    /**
     * 判断是否为高优先级缺陷
     *
     * @param code 等级编码
     * @return 致命或严重则为 true
     */
    public static boolean isHighPriority(String code) {
        return CRITICAL.code.equals(code) || MAJOR.code.equals(code);
    }

}
