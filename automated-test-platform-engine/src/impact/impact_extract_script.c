/**
 * @file impact_extract_script.c
 * TypeScript / JavaScript 依赖与符号提取
 * <p>
 * 使用 tree-sitter-typescript；若主语法因 JSX 报错则回退 tree-sitter-tsx。
 * 同一套提取器也服务 Vue 的 `<script>` / `<script setup>` 块。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_extract.h"
#include "impact_grammars.h"
#include "impact_constants.h"

#include <string.h>

/** TS/JS 查询 */
static const char SCRIPT_QUERY[] =
    "(import_statement source: (string) @dependency.import)\n"
    "(export_statement source: (string) @dependency.export)\n"
    "((call_expression function: (identifier) @_require_fn arguments: (arguments (string) "
    "@dependency.require))\n"
    " (#eq? @_require_fn \"require\"))\n"
    "(function_declaration) @symbol.function\n"
    "(class_declaration) @symbol.type\n"
    "(interface_declaration) @symbol.type\n"
    "(enum_declaration) @symbol.type\n"
    "(lexical_declaration (variable_declarator value: (arrow_function))) @symbol.arrow\n"
    "(import_statement (import_clause (identifier) @import.default))\n"
    "(import_statement (import_clause (named_imports (import_specifier) @import.named)))\n"
    "(import_statement (import_clause (namespace_import (identifier) @import.namespace)))\n";

/**
 * 依赖所在语句行号
 *
 * @param node 节点
 * @param line_offset 行号偏移
 * @return 行号
 */
static int script_statement_line(const TSNode* node, int line_offset) {
    TSNode current = *node;

    for (int depth = 0; depth < IMPACT_EXTRACT_MAX_PARENT_DEPTH; ++depth) {
        if (ts_node_is_null(current)) {
            break;
        }
        const char* type = ts_node_type(current);
        if (strcmp(type, "import_statement") == 0 || strcmp(type, "export_statement") == 0 ||
            strcmp(type, "call_expression") == 0) {
            return impact_node_line(&current, line_offset);
        }
        current = ts_node_parent(current);
    }

    return impact_node_line(node, line_offset);
}

/**
 * 追加导入名到集合
 *
 * @param context 提取上下文
 * @param node 名称节点
 * @return 0 成功，-1 内存不足
 */
static int script_add_import_name(ImpactExtractContext* context, TSNode node) {
    if (context->imports == NULL || ts_node_is_null(node)) {
        return 0;
    }

    const uint32_t start = ts_node_start_byte(node);
    const uint32_t end = ts_node_end_byte(node);
    if (end <= start || (size_t)end > context->length) {
        return 0;
    }

    return impact_name_set_add(context->imports, context->source + start, (size_t)(end - start));
}

/**
 * 箭头函数常量符号
 *
 * @param context 提取上下文
 * @param declaration lexical_declaration 节点
 * @return 0 成功，-1 内存不足
 */
static int script_add_arrow_symbols(ImpactExtractContext* context, TSNode declaration) {
    const uint32_t count = ts_node_named_child_count(declaration);
    const int end_line = impact_node_end_line(&declaration, context->line_offset);

    for (uint32_t index = 0U; index < count; ++index) {
        const TSNode declarator = ts_node_named_child(declaration, index);

        if (strcmp(ts_node_type(declarator), "variable_declarator") != 0) {
            continue;
        }
        const TSNode value = ts_node_child_by_field_name(declarator, "value", 5U);
        if (ts_node_is_null(value) || strcmp(ts_node_type(value), "arrow_function") != 0) {
            continue;
        }
        const TSNode name = ts_node_child_by_field_name(declarator, "name", 4U);
        if (impact_add_symbol(context, name, IMPACT_SYMBOL_FUNCTION,
                              impact_node_line(&declaration, context->line_offset),
                              end_line) != 0) {
            return -1;
        }
    }

    return 0;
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
static int script_capture(ImpactExtractContext* context, const char* name, size_t name_length,
                          TSNode node) {
    if (impact_capture_is(name, name_length, "dependency.import") ||
        impact_capture_is(name, name_length, "dependency.export") ||
        impact_capture_is(name, name_length, "dependency.require")) {
        ImpactDependencyKind kind = IMPACT_DEPENDENCY_IMPORT;

        if (impact_capture_is(name, name_length, "dependency.export")) {
            kind = IMPACT_DEPENDENCY_EXPORT_FROM;
        } else if (impact_capture_is(name, name_length, "dependency.require")) {
            kind = IMPACT_DEPENDENCY_REQUIRE;
        }

        return impact_add_dependency_node(context, node, kind,
                                          script_statement_line(&node, context->line_offset));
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

    if (impact_capture_is(name, name_length, "symbol.arrow")) {
        return script_add_arrow_symbols(context, node);
    }

    if (impact_capture_is(name, name_length, "import.default") ||
        impact_capture_is(name, name_length, "import.namespace")) {
        return script_add_import_name(context, node);
    }

    if (impact_capture_is(name, name_length, "import.named")) {
        const TSNode alias = ts_node_child_by_field_name(node, "alias", 5U);

        if (!ts_node_is_null(alias)) {
            return script_add_import_name(context, alias);
        }
        return script_add_import_name(context, ts_node_child_by_field_name(node, "name", 4U));
    }

    return 0;
}

/**
 * TS/JS 脚本提取
 *
 * @param source 源码
 * @param length 源码长度
 * @param line_offset 行号偏移
 * @param out 输出解析结果
 * @param imports 可选的导入名集合
 * @return 0 成功，-1 失败
 */
int impact_extract_script(const char* source, size_t length, int line_offset, ImpactParsedFile* out,
                          ImpactNameSet* imports) {
    ImpactExtractContext context;

    context.file = out;
    context.source = source;
    context.length = length;
    context.line_offset = line_offset;
    context.imports = imports;

    return impact_run_query(tree_sitter_typescript(), tree_sitter_tsx(), source, length,
                            SCRIPT_QUERY, script_capture, &context);
}
