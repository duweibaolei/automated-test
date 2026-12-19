package com.dwl.common.enums.testmanagement;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用例优先级枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "用例优先级枚举")
public enum CasePriority implements CodedEnum {

    /**
     * 最高
     */
    P0("P0", "最高"),

    /**
     * 较高
     */
    P1("P1", "较高"),

    /**
     * 普通
     */
    P2("P2", "普通");

    /**
     * 优先级编码
     */
    private final String code;

    /**
     * 优先级描述
     */
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 编码
     * @return CasePriority 枚举，若未找到则为 null
     */
    public static CasePriority fromCode(String code) {
        return CodedEnum.fromCode(CasePriority.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(CasePriority.class, code);
    }

}
