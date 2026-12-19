package com.dwl.common.enums.quality;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 失败原因枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "失败原因枚举")
public enum FailureReason implements CodedEnum {

    /**
     * 真实缺陷，需要修复
     */
    BUG("bug", "真实缺陷，需要修复"),

    /**
     * 不稳定用例，需要治理
     */
    FLAKY("flaky", "不稳定用例，需要治理"),

    /**
     * 环境问题，需要优化环境配置
     */
    ENV("env", "环境问题，需要优化环境配置");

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
     * @return FailureReason 枚举，若未找到则为 null
     */
    public static FailureReason fromCode(String code) {
        return CodedEnum.fromCode(FailureReason.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(FailureReason.class, code);
    }

}
