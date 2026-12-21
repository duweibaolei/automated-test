/**
 * @file impact_extract_java.c
 * Java 依赖与符号提取
 * <p>
 * 只使用 tree-sitter-java 的语法树与 query，不再做 token 扫描或花括号配对。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_extract.h"
#include "impact_grammars.h"
#include "impact_constants.h"

#include <string.h>

/** Java 查询 */
static const char JAVA_QUERY[] =
    "(import_declaration) @dependency.import\n"
    "(class_declaration) @symbol.type\n"
    "(interface_declaration) @symbol.type\n"
    "(enum_declaration) @symbol.type\n"
    "(record_declaration) @symbol.type\n"
    "(annotation_type_declaration) @symbol.type\n"
    "(method_declaration) @symbol.method\n"
    "(constructor_declaration) @symbol.method\n";

/**
 * 判断是否空白字符
 *
 * @param value 字符
 * @return 是返回 1
 */
static int is_space(char value) {
    return value == ' ' || value == '\t' || value == '\r' || value == '\n' || value == '\f';
}

/**
 * 跳过后导空白
 *
 * @param source 源码
 * @param cursor 起始偏移
 * @param limit 上限
 * @return 新偏移
 */
static uint32_t skip_space(const char* source, uint32_t cursor, uint32_t limit) {
    while (cursor < limit && is_space(source[cursor])) {
        ++cursor;
    }

    return cursor;
}

/**
 * 从 import 声明重建设明符
 * <p>
 * 去掉 `import`、可选 `static`、结尾 `;` 与全部空白，得到与旧实现一致的
 * `a.b.C` / `a.b.*` 文本。
 * </p>
 *
 * @param node 声明节点
 * @param source 源码
 * @param length 源码长度
 * @param out 输出缓冲区
 * @param capacity 缓冲区容量
 * @return 说明符长度
 */
static int java_import_specifier(const TSNode* node, const char* source, size_t length, char* out,
                                 size_t capacity) {
    size_t written = 0U;

    if (capacity == 0U) {
        return 0;
    }
    out[0] = '\0';

    const uint32_t start = ts_node_start_byte(*node);
    const uint32_t end = ts_node_end_byte(*node);
    if ((size_t)end > length || start >= end) {
        return 0;
    }

    uint32_t cursor = skip_space(source, start, end);
    if (cursor + 6U > end || memcmp(source + cursor, "import", 6U) != 0) {
        return 0;
    }
    cursor = skip_space(source, cursor + 6U, end);
    if (cursor + 6U <= end && memcmp(source + cursor, "static", 6U) == 0) {
        cursor = skip_space(source, cursor + 6U, end);
    }

    uint32_t limit = end;
    while (limit > cursor && (source[limit - 1U] == ';' || is_space(source[limit - 1U]))) {
        --limit;
    }

    while (cursor < limit && written + 1U < capacity) {
        const char value = source[cursor];

        if (!is_space(value)) {
            out[written] = value;
            ++written;
        }
        ++cursor;
    }
    out[written] = '\0';

    return (int)written;
}

/**
 * 类型声明的关键字行号
 *
 * @param node 声明节点
 * @param line_offset 行号偏移
 * @return 行号
 */
static int java_type_line(const TSNode* node, int line_offset) {
    const uint32_t count = ts_node_child_count(*node);

    for (uint32_t index = 0U; index < count; ++index) {
        const TSNode child = ts_node_child(*node, index);
        const char* type = ts_node_type(child);

        if (ts_node_is_named(child)) {
            continue;
        }
        if (strcmp(type, "class") == 0 || strcmp(type, "interface") == 0 ||
            strcmp(type, "enum") == 0 || strcmp(type, "record") == 0) {
            return impact_node_line(&child, line_offset);
        }
    }

    return impact_node_line(node, line_offset);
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
static int java_capture(ImpactExtractContext* context, const char* name, size_t name_length,
                        TSNode node) {
    if (impact_capture_is(name, name_length, "dependency.import")) {
        char buffer[ATP_BUFFER_SIZE_SMALL];
        const int specifier_length = java_import_specifier(&node, context->source, context->length,
                                                           buffer, sizeof(buffer));

        if (specifier_length <= 0) {
            return 0;
        }
        return impact_add_dependency_text(context, buffer, (size_t)specifier_length,
                                          IMPACT_DEPENDENCY_IMPORT,
                                          impact_node_line(&node, context->line_offset));
    }

    if (impact_capture_is(name, name_length, "symbol.type")) {
        const TSNode type_name = ts_node_child_by_field_name(node, "name", 4U);

        return impact_add_symbol(context, type_name, IMPACT_SYMBOL_TYPE,
                                 java_type_line(&node, context->line_offset),
                                 impact_node_end_line(&node, context->line_offset));
    }

    if (impact_capture_is(name, name_length, "symbol.method")) {
        const TSNode method_name = ts_node_child_by_field_name(node, "name", 4U);
        int line = impact_node_line(&method_name, context->line_offset);

        if (line == 0) {
            line = impact_node_line(&node, context->line_offset);
        }
        return impact_add_symbol(context, method_name, IMPACT_SYMBOL_METHOD, line,
                                 impact_node_end_line(&node, context->line_offset));
    }

    return 0;
}

/**
 * Java 提取
 *
 * @param source 源码
 * @param length 源码长度
 * @param line_offset 行号偏移
 * @param out 输出解析结果
 * @return 0 成功，-1 失败
 */
int impact_extract_java(const char* source, size_t length, int line_offset, ImpactParsedFile* out) {
    ImpactExtractContext context;

    context.file = out;
    context.source = source;
    context.length = length;
    context.line_offset = line_offset;
    context.imports = NULL;

    return impact_run_query(tree_sitter_java(), NULL, source, length, JAVA_QUERY, java_capture,
                            &context);
}
