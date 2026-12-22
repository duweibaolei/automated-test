/**
 * @file impact_extract_python.c
 * Python 依赖与符号提取
 * <p>
 * import / from-import 与 def / class 全部来自 tree-sitter-python 语法树；
 * `from x import y` 同时记录 `x` 与 `x.y`，与旧实现保持一致。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_extract.h"
#include "impact_grammars.h"
#include "impact_constants.h"

#include <stdlib.h>
#include <string.h>

/** Python 查询 */
static const char PYTHON_QUERY[] =
    "(import_statement) @dependency.import\n"
    "(import_from_statement) @dependency.from\n"
    "(future_import_statement) @dependency.from\n"
    "(function_definition) @symbol.function\n"
    "(class_definition) @symbol.type\n";

/**
 * 读取文本节点内容并追加依赖
 *
 * @param context 提取上下文
 * @param node 文本节点
 * @param line 行号
 * @return 0 成功，-1 内存不足
 */
static int python_add_node_dependency(ImpactExtractContext* context, TSNode node, int line) {
    return impact_add_dependency_node(context, node, IMPACT_DEPENDENCY_IMPORT, line);
}

/**
 * 处理 import 语句
 *
 * @param context 提取上下文
 * @param statement 语句节点
 * @return 0 成功，-1 内存不足
 */
static int python_import_names(ImpactExtractContext* context, TSNode statement) {
    const uint32_t count = ts_node_named_child_count(statement);
    const int line = impact_node_line(&statement, context->line_offset);

    for (uint32_t index = 0U; index < count; ++index) {
        const TSNode child = ts_node_named_child(statement, index);
        const char* type = ts_node_type(child);
        TSNode name = child;

        if (strcmp(type, "aliased_import") == 0) {
            name = ts_node_child_by_field_name(child, "name", 4U);
        } else if (strcmp(type, "dotted_name") != 0) {
            continue;
        }

        if (python_add_node_dependency(context, name, line) != 0) {
            return -1;
        }
    }

    return 0;
}

/**
 * 定位 from-import 的模块节点
 *
 * @param statement 语句节点
 * @return 模块节点（可能为 null）
 */
static TSNode python_find_from_module(TSNode statement) {
    TSNode module = ts_node_child_by_field_name(statement, "module_name", 11U);
    uint32_t count;
    uint32_t index;

    if (!ts_node_is_null(module)) {
        return module;
    }
    count = ts_node_named_child_count(statement);
    for (index = 0U; index < count; ++index) {
        const TSNode child = ts_node_named_child(statement, index);
        const char* type = ts_node_type(child);

        if (strcmp(type, "relative_import") == 0 || strcmp(type, "dotted_name") == 0) {
            return child;
        }
    }
    return module;
}

/**
 * 读取模块节点文本并截断到缓冲区
 *
 * @param context 提取上下文
 * @param module 模块节点
 * @param buffer 输出缓冲区
 * @param size 缓冲区大小
 * @param out_length 输出长度
 * @return 0 成功，-1 内存不足
 */
static int python_copy_module_text(ImpactExtractContext* context, TSNode module,
                                   char* buffer, size_t size, size_t* out_length) {
    char* text = impact_node_text(&module, context->source, context->length);
    size_t length;

    if (text == NULL) {
        return -1;
    }
    length = strlen(text);
    if (length >= size) {
        length = size - 1U;
    }
    memcpy(buffer, text, length);
    buffer[length] = '\0';
    free(text);
    *out_length = length;
    return 0;
}

/**
 * 追加 from-import 的成员依赖（module.member）
 *
 * @param context 提取上下文
 * @param statement 语句节点
 * @param module 模块节点
 * @param module_buffer 模块文本
 * @param module_length 模块文本长度
 * @param line 行号
 * @return 0 成功，-1 内存不足
 */
static int python_add_from_members(ImpactExtractContext* context, TSNode statement,
                                   TSNode module, const char* module_buffer,
                                   size_t module_length, int line) {
    const uint32_t count = ts_node_named_child_count(statement);
    uint32_t index;

    for (index = 0U; index < count; ++index) {
        const TSNode child = ts_node_named_child(statement, index);
        const char* type = ts_node_type(child);
        char member_buffer[ATP_BUFFER_SIZE_SMALL];
        TSNode name = child;
        size_t member_length;

        if (ts_node_eq(child, module) || strcmp(type, "wildcard_import") == 0) {
            continue;
        }
        if (strcmp(type, "aliased_import") == 0) {
            name = ts_node_child_by_field_name(child, "name", 4U);
            if (ts_node_is_null(name)) {
                continue;
            }
        } else if (strcmp(type, "dotted_name") != 0) {
            continue;
        }
        member_length = (size_t)(ts_node_end_byte(name) - ts_node_start_byte(name));
        if (member_length + module_length + 2U > sizeof(member_buffer)) {
            continue;
        }
        memcpy(member_buffer, module_buffer, module_length);
        member_buffer[module_length] = '.';
        memcpy(member_buffer + module_length + 1U,
               context->source + ts_node_start_byte(name), member_length);
        member_buffer[module_length + 1U + member_length] = '\0';
        if (impact_add_dependency_text(context, member_buffer,
                                       module_length + 1U + member_length,
                                       IMPACT_DEPENDENCY_IMPORT, line) != 0) {
            return -1;
        }
    }
    return 0;
}

/**
 * 处理 from-import 语句
 *
 * @param context 提取上下文
 * @param statement 语句节点
 * @return 0 成功，-1 内存不足
 */
static int python_from_import(ImpactExtractContext* context, TSNode statement) {
    const TSNode module = python_find_from_module(statement);
    const int line = impact_node_line(&statement, context->line_offset);
    char module_buffer[ATP_BUFFER_SIZE_SMALL];
    size_t module_length = 0U;

    if (ts_node_is_null(module)) {
        return 0;
    }
    if (python_copy_module_text(context, module, module_buffer,
                                sizeof(module_buffer), &module_length) != 0) {
        return -1;
    }
    if (module_length == 0U) {
        return 0;
    }
    if (python_add_node_dependency(context, module, line) != 0) {
        return -1;
    }
    return python_add_from_members(context, statement, module, module_buffer,
                                   module_length, line);
}

/**
 * 查询捕获处理
 *
 * @param context 提取上下文
 * @param name 捕获名
 * @param name_length 捕获名长度
 * @param node 捕获节点
 * @return 0 成功，-1 内存不足
 */
static int python_capture(ImpactExtractContext* context, const char* name, size_t name_length,
                          TSNode node) {
    if (impact_capture_is(name, name_length, "dependency.import")) {
        return python_import_names(context, node);
    }

    if (impact_capture_is(name, name_length, "dependency.from")) {
        return python_from_import(context, node);
    }

    if (impact_capture_is(name, name_length, "symbol.function") ||
        impact_capture_is(name, name_length, "symbol.type")) {
        const TSNode symbol_name = ts_node_child_by_field_name(node, "name", 4U);
        const ImpactSymbolKind kind = impact_capture_is(name, name_length, "symbol.function")
                                    ? IMPACT_SYMBOL_FUNCTION
                                    : IMPACT_SYMBOL_TYPE;

        return impact_add_symbol(context, symbol_name, kind,
                                 impact_node_line(&node, context->line_offset),
                                 impact_node_end_line(&node, context->line_offset));
    }

    return 0;
}

/**
 * Python 提取
 *
 * @param source 源码
 * @param length 源码长度
 * @param line_offset 行号偏移
 * @param out 输出解析结果
 * @return 0 成功，-1 失败
 */
int impact_extract_python(const char* source, size_t length, int line_offset,
                          ImpactParsedFile* out) {
    ImpactExtractContext context;

    context.file = out;
    context.source = source;
    context.length = length;
    context.line_offset = line_offset;
    context.imports = NULL;

    return impact_run_query(tree_sitter_python(), NULL, source, length, PYTHON_QUERY,
                            python_capture, &context);
}
