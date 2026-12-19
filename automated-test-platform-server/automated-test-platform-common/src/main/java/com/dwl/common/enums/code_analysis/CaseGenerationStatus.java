package com.dwl.common.enums.code_analysis;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * AI 用例生成状态枚举
 *
 * @Author ByDWL
 */
@AllArgsConstructor
@Getter
@Schema(description = "AI 用例生成状态枚举")
public enum CaseGenerationStatus implements CodedEnum {

    /**
     * 待生成
     */
    PENDING("pending", "待生成"),

    /**
     * 生成中
     */
    GENERATING("generating", "生成中"),

    /**
     * 已生成
     */
    GENERATED("generated", "已生成"),

    /**
     * 已跳过
     */
    SKIPPED("skipped", "已跳过"),

    /**
     * 失败
     */
    FAILED("failed", "失败");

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
     * @return CaseGenerationStatus 枚举，若未找到则为 null
     */
    public static CaseGenerationStatus fromCode(String code) {
        return CodedEnum.fromCode(CaseGenerationStatus.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(CaseGenerationStatus.class, code);
    }

}
