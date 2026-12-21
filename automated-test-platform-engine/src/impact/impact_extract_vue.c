/**
 * @file impact_extract_vue.c
 * Vue 单文件组件依赖与符号提取
 * <p>
 * `<script>` / `<script setup>` 块交给 tree-sitter-typescript 解析；模板块只做
 * 组件标签与动态 `:is` 字符串提取。注意：仓库未 vendor tree-sitter-vue，
 * 因此模板部分不是完整 HTML 语法树，而是受限于 SFC 标签形态的确定性扫描。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_extract.h"
#include "impact_constants.h"

#include <stdlib.h>
#include <string.h>

/** 未找到子串 */
#define IMPACT_NOT_FOUND ((size_t)-1)

/**
 * 判断是否空白字符
 *
 * @param value 字符
 * @return 是返回 1
 */
static int vue_is_space(char value) {
    return value == ' ' || value == '\t' || value == '\r' || value == '\n' || value == '\f';
}

/**
 * 判断标签名合法字符
 *
 * @param value 字符
 * @return 合法返回 1
 */
static int vue_is_tag_char(char value) {
    return (value >= 'a' && value <= 'z') || (value >= 'A' && value <= 'Z') ||
           (value >= '0' && value <= '9') || value == '-' || value == '_' || value == '.' ||
           value == ':';
}

/**
 * 忽略大小写比较
 *
 * @param left 左值
 * @param right 右值
 * @param length 比较长度
 * @return 相同返回 1
 */
static int vue_equals_ignore_case(const char* left, const char* right, size_t length) {
    for (size_t index = 0U; index < length; ++index) {
        char a = left[index];
        char b = right[index];

        if (a >= 'A' && a <= 'Z') {
            a = (char)(a - 'A' + 'a');
        }
        if (b >= 'A' && b <= 'Z') {
            b = (char)(b - 'A' + 'a');
        }
        if (a != b) {
            return 0;
        }
    }

    return 1;
}

/**
 * 统计区间内换行数
 *
 * @param source 源码
 * @param start 起始偏移
 * @param end 结束偏移
 * @return 换行数
 */
static size_t vue_count_lines(const char* source, size_t start, size_t end) {
    size_t count = 0U;

    for (size_t cursor = start; cursor < end; ++cursor) {
        if (source[cursor] == '\n') {
            ++count;
        }
    }

    return count;
}

/**
 * 忽略大小写查找子串
 *
 * @param source 源码
 * @param length 源码长度
 * @param start 起始偏移
 * @param needle 小写子串
 * @return 偏移，未找到返回 IMPACT_NOT_FOUND
 */
static size_t vue_find_ignore_case(const char* source, size_t length, size_t start,
                                   const char* needle) {
    const size_t needle_length = strlen(needle);

    if (needle_length == 0U || start >= length || length - start < needle_length) {
        return IMPACT_NOT_FOUND;
    }

    for (size_t cursor = start; cursor + needle_length <= length; ++cursor) {
        if (vue_equals_ignore_case(source + cursor, needle, needle_length)) {
            return cursor;
        }
    }

    return IMPACT_NOT_FOUND;
}

/**
 * 查找标签结束的 '>'
 *
 * @param source 源码
 * @param length 源码长度
 * @param start '<' 偏移
 * @return '>' 偏移，未找到返回 length
 */
static size_t vue_find_tag_end(const char* source, size_t length, size_t start) {
    char quote = '\0';

    for (size_t cursor = start + 1U; cursor < length; ++cursor) {
        const char value = source[cursor];

        if (quote != '\0') {
            if (value == quote) {
                quote = '\0';
            }
            continue;
        }
        if (value == '"' || value == '\'') {
            quote = value;
            continue;
        }
        if (value == '>') {
            return cursor;
        }
    }

    return length;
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
static int vue_kebab_to_pascal(const char* name, size_t length, char* out, size_t capacity) {
    size_t written = 0U;
    int upper = 1;

    for (size_t cursor = 0U; cursor < length; ++cursor) {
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

/**
 * 追加模板组件依赖
 *
 * @param context 提取上下文
 * @param name 标签名
 * @param length 标签名长度
 * @param line 行号
 * @return 0 成功，-1 内存不足
 */
static int vue_add_component(ImpactExtractContext* context, const char* name, size_t length,
                             int line) {
    char canonical[ATP_BUFFER_SIZE_FRAGMENT];

    if (length == 0U) {
        return 0;
    }
    if (name[0] >= 'A' && name[0] <= 'Z') {
        return impact_add_dependency_text(context, name, length, IMPACT_DEPENDENCY_COMPONENT, line);
    }
    if (memchr(name, '-', length) == NULL) {
        return 0;
    }

    // kebab-case 只认实际导入的组件，避免把 el-row 等第三方组件当仓库文件
    if (vue_kebab_to_pascal(name, length, canonical, sizeof(canonical)) <= 0) {
        return 0;
    }
    if (!impact_name_set_contains(context->imports, canonical)) {
        return 0;
    }

    return impact_add_dependency_text(context, canonical, strlen(canonical),
                                      IMPACT_DEPENDENCY_COMPONENT, line);
}

/**
 * 处理动态组件字符串值
 *
 * @param context 提取上下文
 * @param raw 原始属性值
 * @param raw_length 原始长度
 * @param line 行号
 * @return 0 成功，-1 内存不足
 */
static int vue_add_dynamic_component(ImpactExtractContext* context, const char* raw,
                                     size_t raw_length, int line) {
    while (raw_length > 0U && vue_is_space(raw[0])) {
        ++raw;
        --raw_length;
    }
    while (raw_length > 0U && vue_is_space(raw[raw_length - 1U])) {
        --raw_length;
    }
    if (raw_length < 2U) {
        return 0;
    }

    const char quote = raw[0];
    if ((quote != '\'' && quote != '"' && quote != '`') || raw[raw_length - 1U] != quote) {
        // 非字符串字面量表达式（如：is="current"）不在静态分析范围
        return 0;
    }
    ++raw;
    raw_length -= 2U;

    while (raw_length > 0U && vue_is_space(raw[0])) {
        ++raw;
        --raw_length;
    }
    while (raw_length > 0U && vue_is_space(raw[raw_length - 1U])) {
        --raw_length;
    }
    if (raw_length == 0U) {
        return 0;
    }

    if (raw[0] == '.' || (raw[0] == '@' && raw_length > 1U && raw[1] == '/') ||
        (raw[0] == '~' && raw_length > 1U && raw[1] == '/') || memchr(raw, '/', raw_length) != NULL) {
        return impact_add_dependency_text(context, raw, raw_length, IMPACT_DEPENDENCY_IMPORT, line);
    }

    return vue_add_component(context, raw, raw_length, line);
}

/**
 * 从标签属性中提取 is
 *
 * @param source 源码
 * @param start 属性起始偏移
 * @param end 属性结束偏移
 * @param out_value 输出属性值
 * @param out_length 输出属性值长度
 * @return 找到返回 1
 */
static int vue_parse_is_attribute(const char* source, size_t start, size_t end,
                                  const char** out_value, size_t* out_length) {
    size_t cursor = start;

    while (cursor < end) {
        while (cursor < end && vue_is_space(source[cursor])) {
            ++cursor;
        }
        if (cursor >= end) {
            break;
        }
        const size_t name_start = cursor;
        while (cursor < end && !vue_is_space(source[cursor]) && source[cursor] != '=' &&
               source[cursor] != '>') {
            ++cursor;
        }
        const size_t name_length = cursor - name_start;
        if (name_length == 0U) {
            ++cursor;
            continue;
        }
        while (cursor < end && vue_is_space(source[cursor])) {
            ++cursor;
        }
        if (cursor >= end || source[cursor] != '=') {
            continue;
        }
        ++cursor;
        while (cursor < end && vue_is_space(source[cursor])) {
            ++cursor;
        }

        const int is_is = (name_length == 2U && memcmp(source + name_start, "is", 2U) == 0) ||
                (name_length == 3U && memcmp(source + name_start, ":is", 3U) == 0) ||
                (name_length == 9U && memcmp(source + name_start, "v-bind:is", 9U) == 0);

        if (cursor < end && (source[cursor] == '"' || source[cursor] == '\'')) {
            const char quote = source[cursor];

            ++cursor;
            const size_t value_start = cursor;
            while (cursor < end && source[cursor] != quote) {
                ++cursor;
            }
            if (is_is) {
                *out_value = source + value_start;
                *out_length = cursor - value_start;
                return 1;
            }
            if (cursor < end) {
                ++cursor;
            }
        } else {
            const size_t value_start = cursor;

            while (cursor < end && !vue_is_space(source[cursor]) && source[cursor] != '>') {
                ++cursor;
            }
            if (is_is) {
                *out_value = source + value_start;
                *out_length = cursor - value_start;
                return 1;
            }
        }
    }

    return 0;
}

/**
 * 扫描 script 块
 *
 * @param context 提取上下文
 * @param imports 导入名集合
 * @return 0 成功，-1 失败
 */
static int vue_scan_scripts(ImpactExtractContext* context, ImpactNameSet* imports) {
    const char* source = context->source;
    const size_t length = context->length;
    size_t cursor = 0U;

    while (cursor < length) {
        if (cursor + 4U <= length && memcmp(source + cursor, "<!--", 4U) == 0) {
            const size_t end = vue_find_ignore_case(source, length, cursor + 4U, "-->");

            if (end == IMPACT_NOT_FOUND) {
                break;
            }
            cursor = end + 3U;
            continue;
        }

        if (source[cursor] != '<' || cursor + 7U > length ||
            !vue_equals_ignore_case(source + cursor, "<script", 7U)) {
            ++cursor;
            continue;
        }

        const size_t comment = cursor + 7U;
        if (comment < length && !vue_is_space(source[comment]) && source[comment] != '>' &&
            source[comment] != '/') {
            ++cursor;
            continue;
        }

        {
            const size_t tag_end = vue_find_tag_end(source, length, cursor);

            if (tag_end >= length) {
                break;
            }
            size_t check = tag_end;
            while (check > cursor && vue_is_space(source[check - 1U])) {
                --check;
            }
            if (check > cursor && source[check - 1U] == '/') {
                cursor = tag_end + 1U;
                continue;
            }

            size_t close = vue_find_ignore_case(source, length, tag_end + 1U, "</script");
            if (close == IMPACT_NOT_FOUND) {
                break;
            }

            const size_t content_start = tag_end + 1U;
            const int line_offset = (int)vue_count_lines(source, 0U, content_start);
            if (impact_extract_script(source + content_start, close - content_start, line_offset,
                                      context->file, imports) != 0) {
                return -1;
            }

            close += 8U;
            while (close < length && source[close] != '>') {
                ++close;
            }
            cursor = close < length ? close + 1U : length;
        }
    }

    return 0;
}

/**
 * 扫描 template 块
 *
 * @param context 提取上下文
 * @return 0 成功，-1 失败
 */
static int vue_scan_template(ImpactExtractContext* context) {
    const char* source = context->source;
    const size_t length = context->length;
    size_t cursor = 0U;
    int template_depth = 0;

    while (cursor < length) {
        if (cursor + 4U <= length && memcmp(source + cursor, "<!--", 4U) == 0) {
            const size_t end = vue_find_ignore_case(source, length, cursor + 4U, "-->");

            if (end == IMPACT_NOT_FOUND) {
                break;
            }
            cursor = end + 3U;
            continue;
        }
        if (source[cursor] != '<') {
            ++cursor;
            continue;
        }

        {
            size_t name_cursor = cursor + 1U;
            int closing = 0;

            if (name_cursor < length && source[name_cursor] == '/') {
                closing = 1;
                ++name_cursor;
            }
            const size_t name_start = name_cursor;
            while (name_cursor < length && vue_is_tag_char(source[name_cursor])) {
                ++name_cursor;
            }
            const size_t name_length = name_cursor - name_start;
            if (name_length == 0U) {
                ++cursor;
                continue;
            }

            const size_t tag_end = vue_find_tag_end(source, length, cursor);
            if (tag_end >= length) {
                break;
            }

            // script/style 内容不是模板，整块跳过，避免其中的字符串被当作标签
            if (!closing && (name_length == 6U || name_length == 5U)) {
                const int is_script = name_length == 6U &&
                                      vue_equals_ignore_case(source + name_start, "script", 6U);
                const int is_style = name_length == 5U &&
                                     vue_equals_ignore_case(source + name_start, "style", 5U);

                if (is_script || is_style) {
                    const char* closer = is_script ? "</script" : "</style";
                    const size_t close =
                        vue_find_ignore_case(source, length, tag_end + 1U, closer);

                    if (close == IMPACT_NOT_FOUND) {
                        break;
                    }
                    size_t after = close + (is_script ? 8U : 7U);
                    while (after < length && source[after] != '>') {
                        ++after;
                    }
                    cursor = after < length ? after + 1U : length;
                    continue;
                }
            }

            if (closing) {
                if (name_length == 8U &&
                    vue_equals_ignore_case(source + name_start, "template", 8U) &&
                    template_depth > 0) {
                    --template_depth;
                }
                cursor = tag_end + 1U;
                continue;
            }

            if (name_length == 8U && vue_equals_ignore_case(source + name_start, "template", 8U)) {
                ++template_depth;
                cursor = tag_end + 1U;
                continue;
            }

            if (template_depth > 0) {
                const int line = (int)vue_count_lines(source, 0U, cursor) + 1;

                if (name_length == 9U &&
                    vue_equals_ignore_case(source + name_start, "component", 9U)) {
                    const char* value = NULL;
                    size_t value_length = 0U;

                    if (vue_parse_is_attribute(source, name_cursor, tag_end, &value, &value_length) &&
                        vue_add_dynamic_component(context, value, value_length, line) != 0) {
                        return -1;
                    }
                } else if (vue_add_component(context, source + name_start, name_length, line) != 0) {
                    return -1;
                }
            }

            cursor = tag_end + 1U;
        }
    }

    return 0;
}

/**
 * Vue 单文件组件提取
 *
 * @param source 源码
 * @param length 源码长度
 * @param out 输出解析结果
 * @return 0 成功，-1 失败
 */
int impact_extract_vue(const char* source, size_t length, ImpactParsedFile* out) {
    ImpactNameSet imports;
    ImpactExtractContext context;

    impact_name_set_init(&imports);

    context.file = out;
    context.source = source;
    context.length = length;
    context.line_offset = 0;
    context.imports = &imports;

    int rc = vue_scan_scripts(&context, &imports);
    if (rc == 0) {
        rc = vue_scan_template(&context);
    }

    impact_name_set_release(&imports);

    return rc;
}
