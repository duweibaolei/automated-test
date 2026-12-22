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
#include "impact_constants.h"

#include <stdlib.h>
#include <string.h>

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
 * 解析源码并在失败语法上尝试后备语法
 *
 * @param parser 解析器（已设置主语法）
 * @param source 源码
 * @param parse_length 解析长度
 * @param fallback 后备语法，可为 NULL
 * @param out_language 产出该树的实际语法
 * @return 语法树，失败返回 NULL
 */
static TSTree* query_parse_source(TSParser* parser, const char* source,
                                  uint32_t parse_length, const TSLanguage* fallback,
                                  const TSLanguage** out_language) {
    TSTree* tree = ts_parser_parse_string(parser, NULL, source, parse_length);

    if (tree != NULL && fallback != NULL && ts_node_has_error(ts_tree_root_node(tree))) {
        TSTree* retried;

        if (ts_parser_set_language(parser, fallback)) {
            retried = ts_parser_parse_string(parser, NULL, source, parse_length);
            if (retried != NULL) {
                ts_tree_delete(tree);
                tree = retried;
                // 查询必须使用产出该树的语法编译
                *out_language = fallback;
            }
        }
    }
    return tree;
}

/**
 * 在语法树上编译查询并执行捕获分发
 *
 * @param tree 语法树
 * @param language 与语法树匹配的语法
 * @param query_source 查询文本
 * @param handler 捕获回调
 * @param context 提取上下文
 * @return 0 成功，-1 查询失败或回调失败
 */
static int query_execute_tree(TSTree* tree, const TSLanguage* language,
                              const char* query_source, ImpactCaptureHandler handler,
                              ImpactExtractContext* context) {
    TSQueryMatch match;
    TSQueryError error_type = TSQueryErrorNone;
    uint32_t error_offset = 0U;
    TSQuery* query;
    TSQueryCursor* cursor;
    int rc = 0;

    query = ts_query_new(language, query_source, (uint32_t)strlen(query_source),
                         &error_offset, &error_type);
    if (query == NULL) {
        return -1;
    }
    cursor = ts_query_cursor_new();
    if (cursor == NULL) {
        ts_query_delete(query);
        return -1;
    }
    ts_query_cursor_exec(cursor, query, ts_tree_root_node(tree));
    while (ts_query_cursor_next_match(cursor, &match)) {
        uint32_t capture_index;

        if (match.capture_count > IMPACT_QUERY_CAPTURE_LIMIT) {
            continue;
        }
        for (capture_index = 0U; capture_index < match.capture_count; ++capture_index) {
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
    return rc;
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
    const TSLanguage* active_language = language;
    const uint32_t parse_length = length > 0xFFFFFFFFU ? 0xFFFFFFFFU : (uint32_t)length;
    TSParser* parser;
    TSTree* tree;
    int rc;

    if (language == NULL || source == NULL || query_source == NULL || handler == NULL ||
        context == NULL) {
        return 0;
    }
    parser = ts_parser_new();
    if (parser == NULL || !ts_parser_set_language(parser, language)) {
        ts_parser_delete(parser);
        return -1;
    }
    tree = query_parse_source(parser, source, parse_length, fallback, &active_language);
    if (tree == NULL) {
        ts_parser_delete(parser);
        return -1;
    }
    rc = query_execute_tree(tree, active_language, query_source, handler, context);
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
