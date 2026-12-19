package com.dwl.common.constant.common;

import io.swagger.v3.oas.annotations.media.Schema;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 范围规则常量
 * <p>
 * 统一维护用例范围、页面匹配使用的通配符。
 *
 * @Author ByDWL
 */
@Schema(description = """
        范围规则常量
        
        统一维护用例范围、页面匹配使用的通配符。
        """)
public final class ScopeConstant {

    /**
     * 范围路径通配符，表示匹配全部页面
     */
    public static final String PATH_WILDCARD = "*";

    private ScopeConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
