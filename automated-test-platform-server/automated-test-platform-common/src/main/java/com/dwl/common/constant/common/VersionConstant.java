package com.dwl.common.constant.common;

import io.swagger.v3.oas.annotations.media.Schema;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 版本号常量
 * <p>
 * 统一维护业务数据的初始版本值。
 *
 * @Author ByDWL
 */
@Schema(description = """
        版本号常量
        
        统一维护业务数据的初始版本值。
        """)
public final class VersionConstant {

    /**
     * 默认版本号
     */
    public static final int DEFAULT_VERSION = 1;

    private VersionConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
