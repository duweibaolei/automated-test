/**
 * @file vue_text.c
 * Vue 单文件组件文本扫描辅助实现
 *
 * @Author ByDWL
 */

#include "extract/vue/vue_text.h"

/**
 * 判断是否空白字符
 *
 * @param value 字符
 * @return 是返回 1
 */
int vue_is_space(char value) {
    return value == ' ' || value == '\t' || value == '\r' || value == '\n' || value == '\f';
}

/**
 * 判断标签名合法字符
 *
 * @param value 字符
 * @return 合法返回 1
 */
int vue_is_tag_char(char value) {
    return (value >= 'a' && value <= 'z') || (value >= 'A' && value <= 'Z') ||
           (value >= '0' && value <= '9') || value == '-' || value == '_' ||
           value == '.' || value == ':';
}

/**
 * 查找标签结束的 '>'
 *
 * @param source 源码
 * @param length 源码长度
 * @param start '<' 偏移
 * @return '>' 偏移，未找到返回 length
 */
size_t vue_find_tag_end(const char* source, size_t length, size_t start) {
    size_t cursor = start + 1U;
    char quote = '\0';

    while (cursor < length) {
        const char value = source[cursor];

        if (quote != '\0') {
            if (value == quote) {
                quote = '\0';
            }
        } else if (value == '"' || value == '\'') {
            quote = value;
        } else if (value == '>') {
            return cursor;
        }
        ++cursor;
    }
    return length;
}

/**
 * 去除字符串两端空白
 *
 * @param raw 文本指针（输入输出）
 * @param length 文本长度（输入输出）
 */
void vue_trim_range(const char** raw, size_t* length) {
    const char* start = *raw;
    size_t size = *length;

    while (size > 0U && vue_is_space(start[0]) != 0) {
        ++start;
        --size;
    }
    while (size > 0U && vue_is_space(start[size - 1U]) != 0) {
        --size;
    }
    *raw = start;
    *length = size;
}

/**
 * 跳过空白字符
 *
 * @param cursor 当前指针
 * @param end 结束指针
 * @return 新指针
 */
const char* vue_skip_spaces(const char* cursor, const char* end) {
    while (cursor < end && vue_is_space(*cursor) != 0) {
        ++cursor;
    }
    return cursor;
}

/**
 * kebab-case 转 PascalCase
 *
 * @param name 名称
 * @param length 名称长度
 * @param out 输出缓冲区
 * @param capacity 缓冲区容量
 * @return 名称长度
 */
int vue_kebab_to_pascal(const char* name, size_t length, char* out, size_t capacity) {
    size_t cursor;
    size_t written = 0U;
    int upper = 1;

    for (cursor = 0U; cursor < length; ++cursor) {
        char value = name[cursor];

        if (value == '-') {
            upper = 1;
            continue;
        }
        if (upper) {
            if (value >= 'a' && value <= 'z') {
                value = (char)(value - 'a' + 'A');
            }
            upper = 0;
        }
        if (written + 1U < capacity) {
            out[written] = value;
            ++written;
        }
    }
    out[written] = '\0';
    return (int)written;
}
