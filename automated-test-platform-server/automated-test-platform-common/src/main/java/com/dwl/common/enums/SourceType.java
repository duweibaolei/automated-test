package com.dwl.common.enums;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用例来源枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "用例来源枚举")
public enum SourceType implements CodedEnum {

    /**
     * Webhook自动触发
     */
    AUTO("auto", "Webhook自动触发"),

    /**
     * 手动触发
     */
    MANUAL("manual", "手动触发"),

    /**
     * 定时触发
     */
    SCHEDULED("scheduled", "定时触发"),

    /**
     * 混合修改
     */
    HYBRID("hybrid", "混合修改"),

    /**
     * 外部导入
     */
    IMPORTED("imported", "外部导入");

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
     * @return SourceType 枚举，若未找到则为 null
     */
    public static SourceType fromCode(String code) {
        return CodedEnum.fromCode(SourceType.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(SourceType.class, code);
    }

    /**
     * 判断来源是否由人工参与维护
     *
     * @param code 来源编码
     * @return 人工、混合修改或外部导入来源返回 true，空值和自动来源返回 false
     */
    public static boolean isHumanMaintained(String code) {
        return MANUAL.code.equals(code)
                || HYBRID.code.equals(code)
                || IMPORTED.code.equals(code);
    }

}
