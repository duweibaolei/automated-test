package com.dwl.common.enums.testmanagement;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 受影响类型枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "受影响类型枚举")
public enum AffectedType implements CodedEnum {

    /**
     * 新增
     */
    ADDED("added", "新增影响，对应新增的代码功能"),

    /**
     * 修改
     */
    MODIFIED("modified", "修改影响，对应修改的代码功能"),

    /**
     * 删除
     */
    DELETED("deleted", "删除影响，对应删除的代码功能"),

    /**
     * 风险影响，可能受影响的关联功能
     */
    RISK_AFFECTED("risk_affected", "风险影响，可能受影响的关联功能");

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
     * @return AffectedType 枚举，若未找到则为 null
     */
    public static AffectedType fromCode(String code) {
        return CodedEnum.fromCode(AffectedType.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(AffectedType.class, code);
    }

}
