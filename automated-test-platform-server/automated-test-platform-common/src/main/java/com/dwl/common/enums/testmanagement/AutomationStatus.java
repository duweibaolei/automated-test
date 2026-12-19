package com.dwl.common.enums.testmanagement;

import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用例自动化状态枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "用例自动化状态枚举")
public enum AutomationStatus implements CodedEnum {

    /**
     * 已自动化
     */
    AUTOMATED("automated", "已自动化"),

    /**
     * 部分自动化
     */
    PARTIAL("partial", "部分自动化"),

    /**
     * 未自动化
     */
    MANUAL("manual", "未自动化"),

    /**
     * 未知
     */
    UNKNOWN("unknown", "未知");

    /**
     * 状态编码
     */
    private final String code;

    /**
     * 状态描述
     */
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 编码
     * @return AutomationStatus 枚举，若未找到则为 null
     */
    public static AutomationStatus fromCode(String code) {
        return CodedEnum.fromCode(AutomationStatus.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(AutomationStatus.class, code);
    }

    /**
     * 由用例来源派生自动化状态
     *
     * @param source 用例来源
     * @return 自动化状态编码，永不为 null
     */
    public static String fromSource(String source) {
        if (SourceType.AUTO.getCode().equals(source)) {
            return AUTOMATED.getCode();
        }
        if (SourceType.HYBRID.getCode().equals(source)) {
            return PARTIAL.getCode();
        }
        if (SourceType.MANUAL.getCode().equals(source)) {
            return MANUAL.getCode();
        }
        return UNKNOWN.getCode();
    }
}
