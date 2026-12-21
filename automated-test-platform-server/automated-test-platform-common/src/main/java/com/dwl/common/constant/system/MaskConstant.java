package com.dwl.common.constant.system;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 数据脱敏常量
 * <p>
 * 统一维护敏感字段展示使用的掩码。
 *
 * @Author ByDWL
 */
public final class MaskConstant {

    /**
     * 敏感值统一掩码
     */
    public static final String MASKED_VALUE = "******";

    private MaskConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}