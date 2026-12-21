package com.dwl.common.enums.code_analysis.impact;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 影响类型枚举
 * <p>
 * 统一维护影响范围条目的影响类型编码与业务含义，枚举直接持有编码值，
 * 作为跨语言契约的唯一权威入口。C 引擎 impact_constants.h 与本枚举的值对齐。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "影响类型枚举")
public enum ImpactKind implements CodedEnum {

    /**
     * 人工新增条目
     */
    MANUAL_ADDED("manual_added", "人工新增条目"),
    /**
     * 变更文件
     */
    CHANGED_FILE("changed_file", "变更文件"),
    /**
     * 直接依赖方
     */
    DIRECT_DEPENDENT("direct_dependent", "直接依赖方"),
    /**
     * 传递依赖方
     */
    TRANSITIVE_DEPENDENT("transitive_dependent", "传递依赖方"),
    /**
     * 声明符号
     */
    SYMBOL("symbol", "声明符号"),
    /**
     * 改动命中的符号
     */
    CHANGED_SYMBOL("changed_symbol", "改动命中的符号"),
    /**
     * 未知影响类型
     */
    UNKNOWN("unknown", "未知影响类型");

    /**
     * 影响类型编码
     */
    @Schema(description = "影响类型编码")
    private final String code;

    /**
     * 影响类型描述
     */
    @Schema(description = "影响类型描述")
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 影响类型编码
     * @return 匹配的枚举，未找到则为 null
     */
    public static ImpactKind fromCode(String code) {
        return CodedEnum.fromCode(ImpactKind.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 影响类型编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(ImpactKind.class, code);
    }
}