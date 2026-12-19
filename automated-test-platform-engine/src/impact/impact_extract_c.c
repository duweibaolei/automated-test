/**
 * @file impact_extract_c.c
 * C / C++ 依赖与符号提取
 * <p>
 * `#include` 来自 preproc_include；类型与函数来自语法树节点，函数名通过 declarator
 * 链读取，不再依赖花括号配对。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_extract.h"
#include "impact_grammars.h"

#include <string.h>

/** C 查询 */
static const char C_QUERY[] =
    "(preproc_include path: (_) @dependency.include)\n"
    "(struct_specifier) @symbol.type\n"
    "(union_specifier) @symbol.type\n"
    "(enum_specifier) @symbol.type\n"
    "(function_definition) @symbol.function\n"
    "(declaration) @symbol.declaration\n";

/** C++ 查询 */
static const char CPP_QUERY[] =
    "(preproc_include path: (_) @dependency.include)\n"
    "(struct_specifier) @symbol.type\n"
    "(class_specifier) @symbol.type\n"
    "(union_specifier) @symbol.type\n"
    "(enum_specifier) @symbol.type\n"
    "(function_definition) @symbol.function\n"
    "(declaration) @symbol.declaration\n";

/**
 * declarator 解析状态
 */
typedef struct {
    int seen_function;              /**< 是否已遇到 function_declarator */
} CDeclaratorState;

/**
 * 构造空节点
 *
 * @return 空节点
 */
static TSNode c_null_node(void) {
    const TSNode node = {0};

    return node;
}

/**
 * 从 declarator 链读取函数名
 * <p>
 * 允许返回类型指针（`const char* foo(...)`），但拒绝函数指针（`int (*fp)(int)`）：
 * 指针出现在 function_declarator 之后即视为函数指针。
 * </p>
 *
 * @param declarator 声明符节点
 * @param state 解析状态
 * @return 名称节点，非函数返回空节点
 */
static TSNode c_function_name(TSNode declarator, CDeclaratorState* state) {
    TSNode inner;
    uint32_t named_count;

    if (ts_node_is_null(declarator)) {
        return declarator;
    }

    const char* type = ts_node_type(declarator);
    if (strcmp(type, "identifier") == 0 || strcmp(type, "field_identifier") == 0) {
        return state->seen_function ? declarator : c_null_node();
    }
    if (strcmp(type, "pointer_declarator") == 0 || strcmp(type, "reference_declarator") == 0) {
        if (state->seen_function) {
            return c_null_node();
        }
        inner = ts_node_child_by_field_name(declarator, "declarator", 10U);
        return c_function_name(inner, state);
    }
    if (strcmp(type, "function_declarator") == 0) {
        state->seen_function = 1;
        inner = ts_node_child_by_field_name(declarator, "declarator", 10U);
        if (!ts_node_is_null(inner)) {
            return c_function_name(inner, state);
        }
        named_count = ts_node_named_child_count(declarator);
        if (named_count == 0U) {
            return inner;
        }
        return c_function_name(ts_node_named_child(declarator, 0U), state);
    }
    if (strcmp(type, "qualified_identifier") == 0) {
        inner = ts_node_child_by_field_name(declarator, "name", 4U);
        if (ts_node_is_null(inner)) {
            named_count = ts_node_named_child_count(declarator);
            if (named_count == 0U) {
                return inner;
            }
            inner = ts_node_named_child(declarator, named_count - 1U);
        }
        return c_function_name(inner, state);
    }
    if (strcmp(type, "parenthesized_declarator") == 0 ||
        strcmp(type, "array_declarator") == 0 ||
        strcmp(type, "attributed_declarator") == 0) {
        inner = ts_node_child_by_field_name(declarator, "declarator", 10U);
        if (!ts_node_is_null(inner)) {
            return c_function_name(inner, state);
        }
        named_count = ts_node_named_child_count(declarator);
        if (named_count == 0U) {
            return inner;
        }
        return c_function_name(ts_node_named_child(declarator, 0U), state);
    }

    return c_null_node();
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
static int c_capture(ImpactExtractContext* context, const char* capture, size_t capture_length,
                     TSNode node) {
    if (impact_capture_is(capture, capture_length, "dependency.include")) {
        return impact_add_dependency_node(context, node, IMPACT_DEPENDENCY_INCLUDE,
                                          impact_node_line(&node, context->line_offset));
    }

    if (impact_capture_is(capture, capture_length, "symbol.type")) {
        const TSNode type_name = ts_node_child_by_field_name(node, "name", 4U);

        return impact_add_symbol(context, type_name, IMPACT_SYMBOL_TYPE,
                                 impact_node_line(&node, context->line_offset),
                                 impact_node_end_line(&node, context->line_offset));
    }

    if (impact_capture_is(capture, capture_length, "symbol.function")) {
        const TSNode declarator = ts_node_child_by_field_name(node, "declarator", 10U);
        CDeclaratorState state = {0};
        const TSNode function_name = c_function_name(declarator, &state);

        if (ts_node_is_null(function_name) || !state.seen_function) {
            return 0;
        }
        const int line = impact_node_line(&function_name, context->line_offset);
        return impact_add_symbol(context, function_name, IMPACT_SYMBOL_FUNCTION, line,
                                 impact_node_end_line(&node, context->line_offset));
    }

    if (impact_capture_is(capture, capture_length, "symbol.declaration")) {
        const uint32_t count = ts_node_child_count(node);
        const int end_line = impact_node_end_line(&node, context->line_offset);

        for (uint32_t index = 0U; index < count; ++index) {
            const char* field = ts_node_field_name_for_child(node, index);
            CDeclaratorState state = {0};

            if (field == NULL || strcmp(field, "declarator") != 0) {
                continue;
            }
            const TSNode declarator = ts_node_child(node, index);
            const TSNode function_name = c_function_name(declarator, &state);
            if (ts_node_is_null(function_name) || !state.seen_function) {
                continue;
            }
            if (impact_add_symbol(context, function_name, IMPACT_SYMBOL_FUNCTION,
                                  impact_node_line(&function_name, context->line_offset),
                                  end_line) != 0) {
                return -1;
            }
        }

        return 0;
    }

    return 0;
}

/**
 * C/C++ 提取
 *
 * @param source 源码
 * @param length 源码长度
 * @param line_offset 行号偏移
 * @param is_cpp 是否 C++
 * @param out 输出解析结果
 * @return 0 成功，-1 失败
 */
int impact_extract_c(const char* source, size_t length, int line_offset, int is_cpp,
                     ImpactParsedFile* out) {
    ImpactExtractContext context;

    context.file = out;
    context.source = source;
    context.length = length;
    context.line_offset = line_offset;
    context.imports = NULL;

    return impact_run_query(is_cpp ? tree_sitter_cpp() : tree_sitter_c(), NULL, source, length,
                            is_cpp ? CPP_QUERY : C_QUERY, c_capture, &context);
}
