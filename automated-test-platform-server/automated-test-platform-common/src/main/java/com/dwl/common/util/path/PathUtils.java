package com.dwl.common.util.path;

import java.util.Objects;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * 通用路径文本工具
 *
 * @Author ByDWL
 */
public final class PathUtils {

    private PathUtils() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 将 Windows 反斜杠统一为正斜杠，不处理路径裁剪和版本目录
     *
     * @param path 原始路径
     * @return 使用正斜杠的路径，null 返回 ""
     */
    public static String normalizeSeparators(String path) {
        if (Objects.isNull(path)) {
            return "";
        }
        return path.replace('\\', '/');
    }
}