/**
 * @file vue_template.c
 * Vue 模板块组件依赖扫描实现
 * <p>
 * 仓库未 vendor tree-sitter-vue，模板部分采用受限于 SFC 标签形态的确定性扫描：
 * 只提取 PascalCase 组件、已在脚本中导入的 kebab-case 组件与动态 is 字符串。
 * </p>
 *
 * @Author ByDWL
 */

#include "extract/vue/vue_template.h"

#include <string.h>

#include "common/string/engine_string.h"
#include "extract/vue/vue_text.h"
#include "impact_constants.h"

/**
 * 追加模板组件依赖
 *
 * @param context 提取上下文
 * @param name 标签名
 * @param length 标签名长度
 * @param line 行号
 * @return 0 成功，-1 内存不足
 */
static int vue_add_component(ImpactExtractContext* context, const char* name,
                             size_t length, int line) {
    char canonical[ATP_BUFFER_SIZE_FRAGMENT];

    if (length == 0U) {
        return 0;
    }
    if (name[0] >= 'A' && name[0] <= 'Z') {
        return impact_add_dependency_text(context, name, length,
                                          IMPACT_DEPENDENCY_COMPONENT, line);
    }
    if (memchr(name, '-', length) == NULL) {
        return 0;
    }
    // kebab-case 只认实际导入的组件，避免把 el-row 等第三方组件当仓库文件
    if (vue_kebab_to_pascal(name, length, canonical, sizeof(canonical)) <= 0 ||
        !impact_name_set_contains(context->imports, canonical)) {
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
    char quote;

    vue_trim_range(&raw, &raw_length);
    if (raw_length < 2U) {
        return 0;
    }
    quote = raw[0];
    if ((quote != '\'' && quote != '"' && quote != '`') ||
        raw[raw_length - 1U] != quote) {
        // 非字符串字面量表达式（如：is="current"）不在静态分析范围
        return 0;
    }
    ++raw;
    raw_length -= 2U;
    vue_trim_range(&raw, &raw_length);
    if (raw_length == 0U) {
        return 0;
    }
    if (raw[0] == '.' || (raw[0] == '@' && raw_length > 1U && raw[1] == '/') ||
        (raw[0] == '~' && raw_length > 1U && raw[1] == '/') ||
        memchr(raw, '/', raw_length) != NULL) {
        return impact_add_dependency_text(context, raw, raw_length,
                                          IMPACT_DEPENDENCY_IMPORT, line);
    }
    return vue_add_component(context, raw, raw_length, line);
}

/**
 * 判断属性名是否为 is 绑定
 *
 * @param name 属性名
 * @param length 属性名长度
 * @return 是返回 1
 */
static int vue_is_is_attribute(const char* name, size_t length) {
    return (length == 2U && memcmp(name, "is", 2U) == 0) ||
           (length == 3U && memcmp(name, ":is", 3U) == 0) ||
           (length == 9U && memcmp(name, "v-bind:is", 9U) == 0);
}

/**
 * 读取属性值区间
 *
 * @param cursor 当前指针（位于值首字符）
 * @param end 结束指针
 * @param out_value 输出值起始指针
 * @param out_length 输出值长度
 * @param out_next 输出读取后的指针
 */
static void vue_read_attribute_value(const char* cursor, const char* end,
                                     const char** out_value, size_t* out_length,
                                     const char** out_next) {
    const char* value_end;

    if (cursor < end && (*cursor == '"' || *cursor == '\'')) {
        const char quote = *cursor;
        const char* scan = cursor + 1;

        while (scan < end && *scan != quote) {
            ++scan;
        }
        *out_value = cursor + 1;
        *out_length = (size_t)(scan - (cursor + 1));
        *out_next = scan < end ? scan + 1 : scan;
        return;
    }
    value_end = cursor;
    while (value_end < end && vue_is_space(*value_end) == 0 && *value_end != '>') {
        ++value_end;
    }
    *out_value = cursor;
    *out_length = (size_t)(value_end - cursor);
    *out_next = value_end;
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
    const char* cursor = source + start;
    const char* limit = source + end;

    while (cursor < limit) {
        const char* name_start;
        const char* name_end;
        const char* value_start;
        size_t value_length;
        const char* next;

        cursor = vue_skip_spaces(cursor, limit);
        if (cursor >= limit) {
            break;
        }
        name_start = cursor;
        while (cursor < limit && vue_is_space(*cursor) == 0 && *cursor != '=' &&
               *cursor != '>') {
            ++cursor;
        }
        name_end = cursor;
        if (name_end == name_start) {
            ++cursor;
            continue;
        }
        cursor = vue_skip_spaces(cursor, limit);
        if (cursor >= limit || *cursor != '=') {
            continue;
        }
        cursor = vue_skip_spaces(cursor + 1, limit);
        vue_read_attribute_value(cursor, limit, &value_start, &value_length, &next);
        if (vue_is_is_attribute(name_start, (size_t)(name_end - name_start)) != 0) {
            *out_value = value_start;
            *out_length = value_length;
            return 1;
        }
        cursor = next;
    }
    return 0;
}

/**
 * 判断标签是否 script/style 原始块
 *
 * @param name 标签名起始指针
 * @param length 标签名长度
 * @return 1 script，2 style，0 其他
 */
static int vue_raw_block_kind(const char* name, size_t length) {
    if (length == 6U && atp_equals_ignore_case(name, "script", 6U) != 0) {
        return 1;
    }
    if (length == 5U && atp_equals_ignore_case(name, "style", 5U) != 0) {
        return 2;
    }
    return 0;
}

/**
 * 跳过 script/style 原始块
 *
 * @param source 源码
 * @param length 源码长度
 * @param tag_end 开始标签结束偏移
 * @param is_script 是否 script 块
 * @param out_cursor 输出下一个扫描位置
 * @return 0 成功，-1 块未闭合
 */
static int vue_skip_raw_block(const char* source, size_t length, size_t tag_end,
                              int is_script, size_t* out_cursor) {
    const char* closer = is_script != 0 ? "</script" : "</style";
    const size_t close = atp_find_ignore_case(source, length, tag_end + 1U, closer);
    size_t after;

    if (close == ATP_STRING_NOT_FOUND) {
        return -1;
    }
    after = close + (is_script != 0 ? 8U : 7U);
    while (after < length && source[after] != '>') {
        ++after;
    }
    *out_cursor = after < length ? after + 1U : length;
    return 0;
}

/**
 * 处理模板中的组件标签
 *
 * @param context 提取上下文
 * @param name_start 标签名起始偏移
 * @param name_length 标签名长度
 * @param name_cursor 标签名结束偏移
 * @param tag_end 标签结束偏移
 * @return 0 成功，-1 内存不足
 */
static int vue_add_template_component(ImpactExtractContext* context, size_t name_start,
                                      size_t name_length, size_t name_cursor,
                                      size_t tag_end) {
    const char* source = context->source;
    const int line = (int)atp_count_lines(source, 0U, name_start) + 1;

    if (name_length == 9U &&
        atp_equals_ignore_case(source + name_start, "component", 9U) != 0) {
        const char* value = NULL;
        size_t value_length = 0U;

        if (vue_parse_is_attribute(source, name_cursor, tag_end, &value, &value_length) != 0) {
            return vue_add_dynamic_component(context, value, value_length, line);
        }
        return 0;
    }
    return vue_add_component(context, source + name_start, name_length, line);
}

/**
 * 读取模板标签名称与闭合标记
 *
 * @param source 源码
 * @param length 源码长度
 * @param cursor 当前 '<' 偏移
 * @param out_name_start 输出名称起始偏移
 * @param out_name_length 输出名称长度
 * @param out_name_cursor 输出名称结束偏移
 * @param out_closing 输出是否闭合标签
 */
static void vue_read_tag_name(const char* source, size_t length, size_t cursor,
                              size_t* out_name_start, size_t* out_name_length,
                              size_t* out_name_cursor, int* out_closing) {
    size_t name_cursor = cursor + 1U;
    int closing = 0;

    if (name_cursor < length && source[name_cursor] == '/') {
        closing = 1;
        ++name_cursor;
    }
    *out_name_start = name_cursor;
    while (name_cursor < length && vue_is_tag_char(source[name_cursor]) != 0) {
        ++name_cursor;
    }
    *out_name_cursor = name_cursor;
    *out_name_length = name_cursor - *out_name_start;
    *out_closing = closing;
}

/**
 * 处理单个模板标签并更新扫描位置
 *
 * @param context 提取上下文
 * @param cursor 当前 '<' 偏移
 * @param template_depth 模板嵌套深度
 * @param out_next 输出下一偏移
 * @return 0 成功，-1 内存不足
 */
static int vue_process_template_tag(ImpactExtractContext* context, size_t cursor,
                                    int* template_depth, size_t* out_next) {
    const char* source = context->source;
    const size_t length = context->length;
    size_t name_cursor;
    size_t name_start;
    size_t name_length;
    size_t tag_end;
    int closing = 0;

    vue_read_tag_name(source, length, cursor, &name_start, &name_length, &name_cursor,
                      &closing);
    if (name_length == 0U) {
        *out_next = cursor + 1U;
        return 0;
    }
    tag_end = vue_find_tag_end(source, length, cursor);
    if (tag_end >= length) {
        *out_next = length;
        return 0;
    }
    // script/style 内容不是模板，整块跳过，避免其中的字符串被当作标签
    if (!closing) {
        const int raw_kind = vue_raw_block_kind(source + name_start, name_length);

        if (raw_kind != 0) {
            if (vue_skip_raw_block(source, length, tag_end, raw_kind == 1, out_next) != 0) {
                *out_next = length;
            }
            return 0;
        }
    }
    if (closing) {
        if (name_length == 8U &&
            atp_equals_ignore_case(source + name_start, "template", 8U) != 0 &&
            *template_depth > 0) {
            --(*template_depth);
        }
        *out_next = tag_end + 1U;
        return 0;
    }
    if (name_length == 8U &&
        atp_equals_ignore_case(source + name_start, "template", 8U) != 0) {
        ++(*template_depth);
        *out_next = tag_end + 1U;
        return 0;
    }
    if (*template_depth > 0 &&
        vue_add_template_component(context, name_start, name_length, name_cursor,
                                   tag_end) != 0) {
        return -1;
    }
    *out_next = tag_end + 1U;
    return 0;
}

/**
 * 扫描 template 块中的组件标签与动态 is 字符串
 *
 * @param context 提取上下文
 * @return 0 成功，-1 内存不足
 */
int vue_scan_template(ImpactExtractContext* context) {
    const char* source = context->source;
    const size_t length = context->length;
    size_t cursor = 0U;
    int template_depth = 0;

    while (cursor < length) {
        if (cursor + 4U <= length && memcmp(source + cursor, "<!--", 4U) == 0) {
            const size_t end = atp_find_ignore_case(source, length, cursor + 4U, "-->");

            if (end == ATP_STRING_NOT_FOUND) {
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
            size_t next = cursor;

            if (vue_process_template_tag(context, cursor, &template_depth, &next) != 0) {
                return -1;
            }
            cursor = next;
        }
    }
    return 0;
}
