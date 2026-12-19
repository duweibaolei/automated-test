package com.dwl.common.util.path;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Objects;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * 通用路径文本工具
 *
 * @Author ByDWL
 */
@Schema(description = "通用路径文本工具")
public final class PathUtils {

    private PathUtils() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 将 Windows 反斜杠统一为正斜杠，不处理路径裁剪和版本目录
     *
     * @param path 原始路径
     * @return 使用正斜杠的路径，null 原样返回
     */
    public static String normalizeSeparators(String path) {
        if (Objects.isNull(path)) {
            return null;
        }
        return path.replace('\\', '/');
    }
}
