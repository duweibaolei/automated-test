package com.dwl.common.enums.execution;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 断言类型枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "断言类型枚举")
public enum AssertType implements CodedEnum {

    // 元素存在性
    /**
     * 元素存在
     */
    EXISTS("exists", "元素存在"),
    /**
     * 元素不存在
     */
    NOT_EXISTS("not_exists", "元素不存在"),
    // 元素可见性
    /**
     * 元素可见
     */
    VISIBLE("visible", "元素可见"),
    /**
     * 元素隐藏
     */
    HIDDEN("hidden", "元素隐藏"),
    /**
     * 元素显示
     */
    DISPLAYED("displayed", "元素显示"),
    // 元素状态
    /**
     * 元素启用
     */
    ENABLED("enabled", "元素启用"),
    /**
     * 元素禁用
     */
    DISABLED("disabled", "元素禁用"),
    /**
     * 元素选中
     */
    SELECTED("selected", "元素选中"),
    // 文本内容
    /**
     * 文本等于
     */
    TEXT_EQUALS("text_equals", "文本等于"),
    /**
     * 文本包含
     */
    TEXT_CONTAINS("text_contains", "文本包含"),
    /**
     * 文本以...开头
     */
    TEXT_STARTS_WITH("text_starts_with", "文本以...开头"),
    /**
     * 文本以...结尾
     */
    TEXT_ENDS_WITH("text_ends_with", "文本以...结尾"),
    /**
     * 文本完全匹配
     */
    TEXT_MATCH("text_match", "文本完全匹配"),
    // 属性
    /**
     * 拥有属性
     */
    HAS_ATTRIBUTE("has_attribute", "拥有属性"),
    /**
     * 属性等于
     */
    ATTRIBUTE_EQUALS("attribute_equals", "属性等于"),
    /**
     * 拥有类名
     */
    HAS_CLASS("has_class", "拥有类名"),
    /**
     * 属性检查
     */
    ATTRIBUTE("attribute", "属性检查"),
    // 值
    /**
     * 值等于
     */
    VALUE_EQUALS("value_equals", "值等于"),
    /**
     * 值包含
     */
    VALUE_CONTAINS("value_contains", "值包含"),
    /**
     * 值完全匹配
     */
    VALUE_MATCH("value_match", "值完全匹配"),
    // CSS/样式
    /**
     * 拥有 CSS 属性
     */
    HAS_CSS_PROPERTY("has_css_property", "拥有 CSS 属性"),
    // URL
    /**
     * URL 等于
     */
    URL_EQUALS("url_equals", "URL 等于"),
    /**
     * URL 包含
     */
    URL_CONTAINS("url_contains", "URL 包含"),
    /**
     * URL 完全匹配
     */
    URL_MATCH("url_match", "URL 完全匹配"),
    // 标题
    /**
     * 标题等于
     */
    TITLE_EQUALS("title_equals", "标题等于"),
    /**
     * 标题包含
     */
    TITLE_CONTAINS("title_contains", "标题包含"),
    // 数量
    /**
     * 元素数量等于
     */
    ELEMENT_COUNT_EQUALS("element_count_equals", "元素数量等于"),
    /**
     * 元素数量大于
     */
    ELEMENT_COUNT_GREATER_THAN("element_count_greater_than", "元素数量大于"),
    /**
     * 元素数量检查
     */
    COUNT("count", "元素数量检查"),
    // Cookie
    /**
     * Cookie 存在
     */
    COOKIE_EXISTS("cookie_exists", "Cookie 存在"),
    /**
     * Cookie 等于
     */
    COOKIE_EQUALS("cookie_equals", "Cookie 等于");
    /**
     * 类型编码
     */
    private final String code;

    /**
     * 中文描述
     */
    private final String description;


    /**
     * 根据编码获取枚举
     *
     * @param code 编码
     * @return AssertType 枚举，若未找到则为 null
     */
    public static AssertType fromCode(String code) {
        return CodedEnum.fromCode(AssertType.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(AssertType.class, code);
    }

}
