package com.dwl.common.util.number;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Objects;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * 通用数值空值转换工具
 *
 * <p>只处理 null 归一，不负责负数归零、范围校验或非法字符串解析。
 *
 * @Author ByDWL
 */
@Schema(description = "通用数值空值转换工具")
public final class NumberUtils {

    private NumberUtils() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * Integer 空值按 0 处理
     *
     * @param value 原始值
     * @return 非空整数值
     */
    public static int nullToZero(Integer value) {
        return Objects.isNull(value) ? 0 : value;
    }

    /**
     * Long 空值按 0 处理
     *
     * @param value 原始值
     * @return 非空长整数值
     */
    public static long nullToZero(Long value) {
        return Objects.isNull(value) ? 0L : value;
    }
}
