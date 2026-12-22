/**
 * @file impact_extract_vue.c
 * Vue 单文件组件提取入口
 * <p>
 * 负责按 SFC 结构定位 `<script>` 块并委托脚本提取器，随后调用模板扫描；
 * 文本辅助与模板扫描分别位于 extract/vue 子包。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_extract.h"

#include <string.h>

#include "common/string/engine_string.h"
#include "extract/vue/vue_template.h"
#include "extract/vue/vue_text.h"
#include "impact_constants.h"

/** script 标签解析结果码 */
#define VUE_SCRIPT_NOT_MATCH 0
#define VUE_SCRIPT_HANDLED 1
#define VUE_SCRIPT_STOP 2

/**
 * 判断偏移处是否为 script 开始标签
 *
 * @param source 源码
 * @param length 源码长度
 * @param cursor 偏移
 * @return 是返回 1
 */
static int vue_is_script_open(const char* source, size_t length, size_t cursor) {
    const size_t comment = cursor + 7U;

    if (cursor + 7U > length ||
        atp_equals_ignore_case(source + cursor, "<script", 7U) == 0) {
        return 0;
    }
    // 排除 <scriptx> 这类同前缀标签
    return comment < length &&
                   (vue_is_space(source[comment]) != 0 || source[comment] == '>' ||
                    source[comment] == '/')
               ? 1
               : 0;
}

/**
 * 处理 script 标签块
 *
 * @param context 提取上下文
 * @param imports 导入名集合
 * @param cursor 当前 '<' 偏移
 * @param out_next 输出下一扫描位置
 * @return VUE_SCRIPT_* 结果码，-1 提取失败
 */
static int vue_process_script_tag(ImpactExtractContext* context, ImpactNameSet* imports,
                                  size_t cursor, size_t* out_next) {
    const char* source = context->source;
    const size_t length = context->length;
    size_t tag_end;
    size_t check;
    size_t close;
    size_t content_start;
    size_t after;

    if (vue_is_script_open(source, length, cursor) == 0) {
        return VUE_SCRIPT_NOT_MATCH;
    }
    tag_end = vue_find_tag_end(source, length, cursor);
    if (tag_end >= length) {
        return VUE_SCRIPT_STOP;
    }
    check = tag_end;
    while (check > cursor && vue_is_space(source[check - 1U]) != 0) {
        --check;
    }
    if (check > cursor && source[check - 1U] == '/') {
        *out_next = tag_end + 1U;
        return VUE_SCRIPT_HANDLED;
    }
    close = atp_find_ignore_case(source, length, tag_end + 1U, "</script");
    if (close == ATP_STRING_NOT_FOUND) {
        return VUE_SCRIPT_STOP;
    }
    content_start = tag_end + 1U;
    if (impact_extract_script(source + content_start, close - content_start,
                              (int)atp_count_lines(source, 0U, content_start),
                              context->file, imports) != 0) {
        return -1;
    }
    after = close + 8U;
    while (after < length && source[after] != '>') {
        ++after;
    }
    *out_next = after < length ? after + 1U : length;
    return VUE_SCRIPT_HANDLED;
}

/**
 * 扫描全部 script 块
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
            const int rc = vue_process_script_tag(context, imports, cursor, &next);

            if (rc < 0) {
                return -1;
            }
            if (rc == VUE_SCRIPT_STOP) {
                break;
            }
            cursor = rc == VUE_SCRIPT_HANDLED ? next : cursor + 1U;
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

    int rc;

    impact_name_set_init(&imports);
    context.file = out;
    context.source = source;
    context.length = length;
    context.line_offset = 0;
    context.imports = &imports;

    rc = vue_scan_scripts(&context, &imports);
    if (rc == 0) {
        rc = vue_scan_template(&context);
    }
    impact_name_set_release(&imports);
    return rc;
}
