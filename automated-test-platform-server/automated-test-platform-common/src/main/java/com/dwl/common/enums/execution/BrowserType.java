package com.dwl.common.enums.execution;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 浏览器类型枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "浏览器类型枚举")
public enum BrowserType implements CodedEnum {

    /**
     * Chromium 浏览器
     */
    CHROMIUM("chromium", "Chromium"),
    /**
     * Firefox 浏览器
     */
    FIREFOX("firefox", "Firefox"),
    /**
     * WebKit 浏览器
     */
    WEBKIT("webkit", "WebKit");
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
     * @return BrowserType 枚举，若未找到则为 null
     */
    public static BrowserType fromCode(String code) {
        return CodedEnum.fromCode(BrowserType.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(BrowserType.class, code);
    }

}
