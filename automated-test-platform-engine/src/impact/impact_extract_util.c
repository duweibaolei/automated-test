/**
 * @file impact_extract_util.c
 * 影响分析 tree-sitter 提取公共工具
 * <p>
 * 只提供查询执行、节点文本/行号读取与容器追加等通用能力，不包含语言规则。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_extract.h"

#include <stdlib.h>
#include <string.h>

/** 单次查询最大捕获数 */
#define IMPACT_QUERY_CAPTURE_LIMIT 64U

/**
 * 初始化名称集合
 *
 * @param set 名称集合
 */
void impact_name_set_init(ImpactNameSet* set) {
    if (set == NULL) {
        return;
    }

    set->names = NULL;
    set->count = 0;
    set->capacity = 0;
}

/**
 * 释放名称集合
 *
 * @param set 名称集合
 */
void impact_name_set_release(ImpactNameSet* set) {
    if (set == NULL) {
        return;
    }

    for (int index = 0; index < set->count; ++index) {
        free(set->names[index]);
    }
    free(set->names);
    impact_name_set_init(set);
}

/**
 * 追加名称
 *
 * @param set 名称集合
 * @param value 名称
 * @param length 名称长度
 * @return 0 成功，-1 内存不足
 */
int impact_name_set_add(ImpactNameSet* set, const char* value, size_t length) {
    if (set == NULL || value == NULL || length == 0U || length > 512U) {
        return 0;
    }

    for (int index = 0; index < set->count; ++index) {
        if (strlen(set->names[index]) == length && memcmp(set->names[index], value, length) == 0) {
            return 0;
        }
    }

    char* copy = (char*)malloc(length + 1U);
    if (copy == NULL) {
        return -1;
    }
    memcpy(copy, value, length);
    copy[length] = '\0';

    if (set->count == set->capacity) {
        const int next_capacity = set->capacity == 0 ? 16 : set->capacity * 2;
        char** grown = (char**)realloc(set->names, (size_t)next_capacity * sizeof(char*));

        if (grown == NULL) {
            free(copy);
            return -1;
        }
        set->names = grown;
        set->capacity = next_capacity;
    }

    set->names[set->count] = copy;
    ++set->count;

    return 0;
}

/**
 * 判断名称是否存在
 *
 * @param set 名称集合
 * @param value 名称
 * @return 存在返回 1
 */
int impact_name_set_contains(const ImpactNameSet* set, const char* value) {
    if (set == NULL || value == NULL) {
        return 0;
    }

    for (int index = 0; index < set->count; ++index) {
        if (strcmp(set->names[index], value) == 0) {
            return 1;
        }
    }

    return 0;
}

/**
 * 判断捕获名是否等于指定值
 *
 * @param name 捕获名
 * @param name_length 捕获名长度
 * @param expected 期望名称
 * @return 相同返回 1
 */
int impact_capture_is(const char* name, size_t name_length, const char* expected) {
    const size_t expected_length = strlen(expected);

    return name != NULL && name_length == expected_length &&
           memcmp(name, expected, expected_length) == 0;
}

/**
 * 执行查询
 *
 * @param language 主语法
 * @param fallback 主语法解析出错时的后备语法（可为 NULL）
 * @param source 源码
 * @param length 源码长度
 * @param query_source 查询文本
 * @param handler 捕获回调
 * @param context 提取上下文
 * @return 0 成功，-1 内存不足或查询失败
 */
int impact_run_query(const TSLanguage* language, const TSLanguage* fallback,
                     const char* source, size_t length, const char* query_source,
                     ImpactCaptureHandler handler, ImpactExtractContext* context) {
    TSQueryMatch match;
    TSQueryError error_type = TSQueryErrorNone;
    uint32_t error_offset = 0U;
    const TSLanguage* active_language = language;
    int rc = 0;

    if (language == NULL || source == NULL || query_source == NULL || handler == NULL ||
        context == NULL) {
        return 0;
    }

    const uint32_t parse_length = length > 0xFFFFFFFFU ? 0xFFFFFFFFU : (uint32_t)length;

    TSParser* parser = ts_parser_new();
    if (parser == NULL) {
        return -1;
    }
    if (!ts_parser_set_language(parser, language)) {
        ts_parser_delete(parser);
        return -1;
    }

    TSTree* tree = ts_parser_parse_string(parser, NULL, source, parse_length);
    if (tree == NULL) {
        ts_parser_delete(parser);
        return -1;
    }

    // TS 语法对 .tsx/.jsx 会报错，此时用 TSX 语法重解析一次
    if (fallback != NULL && ts_node_has_error(ts_tree_root_node(tree))) {
        TSTree* retried;

        if (ts_parser_set_language(parser, fallback)) {
            retried = ts_parser_parse_string(parser, NULL, source, parse_length);
            if (retried != NULL) {
                ts_tree_delete(tree);
                tree = retried;
                // 查询必须使用产出该树的语法编译
                active_language = fallback;
            }
        }
    }

    TSQuery* query = ts_query_new(active_language, query_source, (uint32_t)strlen(query_source), &error_offset,
                                  &error_type);
    if (query == NULL) {
        ts_tree_delete(tree);
        ts_parser_delete(parser);
        return -1;
    }

    TSQueryCursor* cursor = ts_query_cursor_new();
    if (cursor == NULL) {
        ts_query_delete(query);
        ts_tree_delete(tree);
        ts_parser_delete(parser);
        return -1;
    }

    const TSNode root = ts_tree_root_node(tree);
    ts_query_cursor_exec(cursor, query, root);

    while (ts_query_cursor_next_match(cursor, &match)) {
        if (match.capture_count > IMPACT_QUERY_CAPTURE_LIMIT) {
            continue;
        }
        for (uint32_t capture_index = 0U; capture_index < match.capture_count; ++capture_index) {
            uint32_t name_length = 0U;
            const char* name = ts_query_capture_name_for_id(
                query, match.captures[capture_index].index, &name_length);

            if (handler(context, name, (size_t)name_length,
                        match.captures[capture_index].node) != 0) {
                rc = -1;
                break;
            }
        }
        if (rc != 0) {
            break;
        }
    }

    ts_query_cursor_delete(cursor);
    ts_query_delete(query);
    ts_tree_delete(tree);
    ts_parser_delete(parser);

    return rc;
}

/**
 * 读取节点文本副本
 *
 * @param node 节点
 * @param source 源码
 * @param length 源码长度
 * @return 新字符串，失败返回 NULL
 */
char* impact_node_text(const TSNode* node, const char* source, size_t length) {
    if (node == NULL || source == NULL || ts_node_is_null(*node)) {
        return NULL;
    }

    const uint32_t start = ts_node_start_byte(*node);
    const uint32_t end = ts_node_end_byte(*node);
    if (end <= start || (size_t)end > length) {
        return NULL;
    }

    const size_t size = (size_t)(end - start);
    char* copy = (char*)malloc(size + 1U);
    if (copy == NULL) {
        return NULL;
    }
    memcpy(copy, source + start, size);
    copy[size] = '\0';

    return copy;
}

/**
 * 节点起始行号
 *
 * @param node 节点
 * @param line_offset 行号偏移
 * @return 行号
 */
int impact_node_line(const TSNode* node, int line_offset) {
    if (node == NULL || ts_node_is_null(*node)) {
        return 0;
    }

    return (int)ts_node_start_point(*node).row + 1 + line_offset;
}

/**
 * 节点结束行号
 *
 * @param node 节点
 * @param line_offset 行号偏移
 * @return 行号
 */
int impact_node_end_line(const TSNode* node, int line_offset) {
    if (node == NULL || ts_node_is_null(*node)) {
        return 0;
    }

    return (int)ts_node_end_point(*node).row + 1 + line_offset;
}

/**
 * 去掉字符串字面量两端的定界符
 *
 * @param text 文本指针（输入输出）
 * @param length 文本长度（输入输出）
 */
void impact_unquote(const char** text, size_t* length) {
    if (text == NULL || length == NULL || *text == NULL || *length < 2U) {
        return;
    }

    const char* value = *text;
    const size_t size = *length;
    const char open = value[0];
    const char close = value[size - 1U];

    if ((open == '"' && close == '"') || (open == '\'' && close == '\'') ||
        (open == '`' && close == '`') || (open == '<' && close == '>')) {
        *text = value + 1;
        *length = size - 2U;
    }
}

/**
 * 追加依赖文本
 *
 * @param context 提取上下文
 * @param text 文本
 * @param length 文本长度
 * @param kind 依赖种类
 * @param line 行号
 * @return 0 成功，-1 内存不足
 */
int impact_add_dependency_text(ImpactExtractContext* context, const char* text, size_t length,
                               ImpactDependencyKind kind, int line) {
    if (context == NULL || context->file == NULL) {
        return 0;
    }

    return impact_parsed_file_add_dependency(context->file, text, length, kind, line);
}

/**
 * 追加节点文本依赖
 *
 * @param context 提取上下文
 * @param node 节点
 * @param kind 依赖种类
 * @param line 行号
 * @return 0 成功，-1 内存不足
 */
int impact_add_dependency_node(ImpactExtractContext* context, TSNode node,
                               ImpactDependencyKind kind, int line) {
    const char* text;
    size_t length;

    if (context == NULL || context->source == NULL || ts_node_is_null(node)) {
        return 0;
    }

    text = context->source + ts_node_start_byte(node);
    length = (size_t)(ts_node_end_byte(node) - ts_node_start_byte(node));
    impact_unquote(&text, &length);

    return impact_add_dependency_text(context, text, length, kind, line);
}

/**
 * 追加符号
 *
 * @param context 提取上下文
 * @param name 名称节点
 * @param kind 符号种类
 * @param line 声明起始行号
 * @param end_line 符号体结束行号
 * @return 0 成功，-1 内存不足
 */
int impact_add_symbol(ImpactExtractContext* context, TSNode name, ImpactSymbolKind kind, int line,
                      int end_line) {
    if (context == NULL || context->file == NULL || context->source == NULL ||
        ts_node_is_null(name)) {
        return 0;
    }

    const uint32_t start = ts_node_start_byte(name);
    const uint32_t end = ts_node_end_byte(name);
    if (end <= start || (size_t)end > context->length) {
        return 0;
    }

    return impact_parsed_file_add_symbol(context->file, context->source + start,
                                         (size_t)(end - start), kind, line, end_line);
}
