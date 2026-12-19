package com.dwl.common.enums;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用例状态枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "用例状态枚举")
public enum CaseStatus implements CodedEnum {

    /**
     * 活跃
     */
    ACTIVE("active", "活跃"),

    /**
     * 不稳定
     */
    UNSTABLE("unstable", "不稳定"),

    /**
     * 已禁用
     */
    DISABLED("disabled", "已禁用"),

    /**
     * 已发布
     */
    PUBLISHED("published", "已发布"),

    /**
     * 草稿
     */
    DRAFT("draft", "草稿");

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
     * @return CaseStatus 枚举，若未找到则为 null
     */
    public static CaseStatus fromCode(String code) {
        return CodedEnum.fromCode(CaseStatus.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(CaseStatus.class, code);
    }

}
