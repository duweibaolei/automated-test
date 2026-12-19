package com.dwl.common.util;

import io.swagger.v3.oas.annotations.media.Schema;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;
import static java.util.Objects.isNull;

/**
 * 字符串处理工具类
 * <p>
 * 只提供空值与空白判断，避免与文本截断、编号生成等专用工具重复。
 *
 * @Author ByDWL
 */
@Schema(description = """
        字符串处理工具类
        
        只提供空值与空白判断，避免与文本截断、编号生成等专用工具重复。
        """)
public final class StringUtils {

    private StringUtils() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 判断字符串是否为 null 或空白串
     *
     * @param source 目标字符串，可为 null
     * @return 为 null、空串或纯空白串时返回 true
     */
    public static boolean isNullOrEmpty(String source) {
        return isNull(source) || source.isBlank();
    }

    /**
     * 判断字符串是否非空白
     *
     * @param source 目标字符串，可为 null
     * @return 不为 null、空串或纯空白串时返回 true
     */
    public static boolean isNotNull(String source) {
        return !isNullOrEmpty(source);
    }
}
