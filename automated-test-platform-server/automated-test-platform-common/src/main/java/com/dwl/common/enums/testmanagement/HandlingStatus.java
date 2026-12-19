package com.dwl.common.enums.testmanagement;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 处理状态枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "处理状态枚举")
public enum HandlingStatus implements CodedEnum {

    /**
     * 待处理，需要人工确认如何处理
     */
    PENDING("pending", "待处理，需要人工确认如何处理"),

    /**
     * 已测试，已完成相关测试验证
     */
    TESTED("tested", "已测试，已完成相关测试验证"),

    /**
     * 已绕过，经评估无需测试或影响可接受
     */
    BYPASSED("bypassed", "已绕过，经评估无需测试或影响可接受");

    /**
     * 编码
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
     * @return HandlingStatus 枚举，若未找到则为 null
     */
    public static HandlingStatus fromCode(String code) {
        return CodedEnum.fromCode(HandlingStatus.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(HandlingStatus.class, code);
    }

}
