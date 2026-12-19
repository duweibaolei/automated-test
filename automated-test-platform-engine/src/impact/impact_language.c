/**
 * @file impact_language.c
 * 影响分析语言识别实现
 * <p>
 * 只按扩展名做确定性映射，不读取文件内容。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_language.h"

#include <string.h>

/** 支持扩展名说明（静态字符串） */
static const char IMPACT_SUPPORTED_EXTENSIONS[] =
    "c, h, cc, cpp, cxx, hpp, hh, hxx, java, py, ts, tsx, js, jsx, mjs, cjs, vue";

/**
 * 忽略大小写比较扩展名
 *
 * @param extension 文件扩展名（不含点）
 * @param expected 期望扩展名
 * @return 相同返回 1
 */
static int extension_equals(const char* extension, const char* expected) {
    size_t index = 0U;

    while (extension[index] != '\0' && expected[index] != '\0') {
        char left = extension[index];
        char right = expected[index];

        if (left >= 'A' && left <= 'Z') {
            left = (char)(left - 'A' + 'a');
        }
        if (right >= 'A' && right <= 'Z') {
            right = (char)(right - 'A' + 'a');
        }
        if (left != right) {
            return 0;
        }
        ++index;
    }

    return extension[index] == '\0' && expected[index] == '\0' ? 1 : 0;
}

/**
 * 按文件路径识别语言
 *
 * @param path 仓库相对路径
 * @return 语言枚举，不支持时返回 IMPACT_LANGUAGE_UNKNOWN
 */
ImpactLanguage impact_language_of_path(const char* path) {
    if (path == NULL) {
        return IMPACT_LANGUAGE_UNKNOWN;
    }

    const char* extension = strrchr(path, '.');
    if (extension == NULL || extension[1] == '\0') {
        return IMPACT_LANGUAGE_UNKNOWN;
    }
    ++extension;

    if (extension_equals(extension, "c")) {
        return IMPACT_LANGUAGE_C;
    }
    if (extension_equals(extension, "h")) {
        // 头文件既可能是 C 也可能是 C++，按 C 处理并通过 #include 关系参与图构建
        return IMPACT_LANGUAGE_C;
    }
    if (extension_equals(extension, "cc") || extension_equals(extension, "cpp") ||
        extension_equals(extension, "cxx")) {
        return IMPACT_LANGUAGE_CPP;
    }
    if (extension_equals(extension, "hpp") || extension_equals(extension, "hh") ||
        extension_equals(extension, "hxx")) {
        return IMPACT_LANGUAGE_CPP;
    }
    if (extension_equals(extension, "java")) {
        return IMPACT_LANGUAGE_JAVA;
    }
    if (extension_equals(extension, "py")) {
        return IMPACT_LANGUAGE_PYTHON;
    }
    if (extension_equals(extension, "ts") || extension_equals(extension, "tsx")) {
        return IMPACT_LANGUAGE_TYPESCRIPT;
    }
    if (extension_equals(extension, "js") || extension_equals(extension, "jsx") ||
        extension_equals(extension, "mjs") || extension_equals(extension, "cjs")) {
        return IMPACT_LANGUAGE_JAVASCRIPT;
    }
    if (extension_equals(extension, "vue")) {
        return IMPACT_LANGUAGE_VUE;
    }

    return IMPACT_LANGUAGE_UNKNOWN;
}

/**
 * 判断扩展名是否属于支持的语言
 *
 * @param path 仓库相对路径
 * @return 支持返回 1，否则 0
 */
int impact_language_is_supported(const char* path) {
    return impact_language_of_path(path) != IMPACT_LANGUAGE_UNKNOWN ? 1 : 0;
}

/**
 * 支持语言的扩展名说明（静态字符串）
 *
 * @return 扩展名列表
 */
const char* impact_language_supported_extensions(void) {
    return IMPACT_SUPPORTED_EXTENSIONS;
}
