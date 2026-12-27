package com.dwl.common.enums.testmanagement.tag;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用例标签分类枚举
 * <p>
 * 定义标签体系的分类维度：来源、场景、风险、模块与自定义
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "用例标签分类枚举")
public enum TagCategory implements CodedEnum {

    /**
     * 来源维度，例如 AI生成
     */
    SOURCE("source", "来源"),

    /**
     * 场景维度，例如 变更回归
     */
    SCENE("scene", "场景"),

    /**
     * 风险维度，例如 高风险
     */
    RISK("risk", "风险"),

    /**
     * 模块维度，例如 模块-登录
     */
    MODULE("module", "模块"),

    /**
     * 人工自定义标签
     */
    CUSTOM("custom", "自定义");

    /**
     * 分类编码
     */
    private final String code;

    /**
     * 分类名称
     */
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 编码
     * @return TagCategory 枚举，未找到返回 null
     */
    public static TagCategory fromCode(String code) {
        return CodedEnum.fromCode(TagCategory.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(TagCategory.class, code);
    }

}
