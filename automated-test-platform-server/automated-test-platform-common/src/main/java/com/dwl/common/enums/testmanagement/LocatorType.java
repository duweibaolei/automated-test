package com.dwl.common.enums.testmanagement;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 元素定位类型枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "元素定位类型枚举")
public enum LocatorType implements CodedEnum {

    /**
     * CSS 选择器
     */
    CSS("css", "CSS 选择器"),

    /**
     * XPath 表达式
     */
    XPATH("xpath", "XPath 表达式"),

    /**
     * ID 属性
     */
    ID("id", "ID 属性"),

    /**
     * data-testid 属性
     */
    DATA_TEST_ID("data-testid", "data-testid 属性"),

    /**
     * Name 属性
     */
    NAME("name", "Name 属性"),

    /**
     * Class Name 属性
     */
    CLASS_NAME("className", "Class Name 属性"),

    /**
     * Tag Name 属性
     */
    TAG_NAME("tagName", "Tag Name 属性"),

    /**
     * 链接文本
     */
    LINK_TEXT("linkText", "链接文本"),

    /**
     * 部分链接文本
     */
    PARTIAL_LINK_TEXT("partialLinkText", "部分链接文本");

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
     * @return LocatorType 枚举，若未找到则为 null
     */
    public static LocatorType fromCode(String code) {
        return CodedEnum.fromCode(LocatorType.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(LocatorType.class, code);
    }

}
