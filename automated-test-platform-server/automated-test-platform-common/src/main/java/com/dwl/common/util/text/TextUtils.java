package com.dwl.common.util.text;

import com.dwl.common.util.StringUtils;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Objects;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * 通用文本空值与截断工具
 *
 * <p>只处理无业务含义的文本归一，不承担字段校验或业务状态判断。
 *
 * @Author ByDWL
 */
@Schema(description = "通用文本空值与截断工具")
public final class TextUtils {

    private TextUtils() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * null 转为空串，其余文本原样返回
     *
     * @param value 原始文本
     * @return 非 null 文本
     */
    public static String nullToEmpty(String value) {
        return Objects.isNull(value) ? "" : value;
    }

    /**
     * 取第一个非空白文本，不裁剪命中值
     *
     * @param values 候选文本
     * @return 第一个非空白文本，全部为空时返回空串
     */
    public static String firstNonBlankOrEmpty(String... values) {
        if (Objects.isNull(values)) {
            return "";
        }
        for (String value : values) {
            if (!StringUtils.isNullOrEmpty(value)) {
                return value;
            }
        }
        return "";
    }

    /**
     * 取第一个非空白文本并去除首尾空白
     *
     * @param values 候选文本
     * @return 裁剪后的首个非空白文本，全部为空时返回 null
     */
    public static String firstNonBlankTrimmed(String... values) {
        if (Objects.isNull(values)) {
            return null;
        }
        for (String value : values) {
            if (!StringUtils.isNullOrEmpty(value)) {
                return value.trim();
            }
        }
        return null;
    }

    /**
     * 按最大长度截断文本，不追加省略号
     *
     * @param value     原始文本
     * @param maxLength 最大保留长度
     * @return 截断后的文本，null 原样返回
     */
    public static String truncate(String value, int maxLength) {
        if (Objects.isNull(value) || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    /**
     * 去除首尾空白后按最大长度截断，不追加省略号
     *
     * @param value     原始文本
     * @param maxLength 最大保留长度
     * @return 裁剪并截断后的文本，null 原样返回
     */
    public static String trimAndTruncate(String value, int maxLength) {
        if (Objects.isNull(value)) {
            return null;
        }
        return truncate(value.trim(), maxLength);
    }
}
