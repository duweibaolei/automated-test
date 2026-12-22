/**
 * @file impact_route_objects.c
 * 前端路由对象与嵌套 children 解析实现
 * <p>
 * 基于词法记号流解析单个路由对象的 path/name/component/children 字段，
 * 支持静态导入标识符、动态 import() 与多层 children 路径拼接。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_routes_internal.h"

#include <stdio.h>
#include <string.h>

/** 单个路由对象的字段解析结果 */
typedef struct {
    char path[IMPACT_SCOPE_PATH_MAX + 1U];      /**< 自身 path */
    char name[IMPACT_SCOPE_PATH_MAX + 1U];      /**< 路由名称 */
    char specifier[IMPACT_SCOPE_PATH_MAX + 1U]; /**< 组件说明符 */
    int children_start;                         /**< children 数组首元素下标 */
    int children_end;                           /**< children 数组结束下标 */
} RouteObjectFields;

/**
 * 复制受限文本
 *
 * @param out 输出缓冲区
 * @param capacity 容量
 * @param text 源文本（可为 NULL）
 */
static void copy_text(char* out, size_t capacity, const char* text) {
    size_t length;

    if (out == NULL || capacity == 0U) {
        return;
    }
    if (text == NULL) {
        out[0] = '\0';
        return;
    }
    length = strlen(text);
    if (length >= capacity) {
        length = capacity - 1U;
    }
    memcpy(out, text, length);
    out[length] = '\0';
}

/**
 * 跳过字段值，停在顶层逗号或对象闭合括号处
 *
 * @param tokens 记号数组
 * @param cursor 当前下标
 * @param end 结束下标
 * @return 停止位置
 */
static int skip_value(const ImpactRouteTokens* tokens, int cursor, int end) {
    int depth = 0;

    while (cursor < end) {
        const ImpactRouteToken* token = &tokens->items[cursor];

        if (token->kind == IMPACT_ROUTE_TOKEN_PUNCT && token->text[1] == '\0') {
            const char value = token->text[0];

            if (value == '(' || value == '[' || value == '{') {
                ++depth;
            } else if (value == ')' || value == ']') {
                depth = depth > 0 ? depth - 1 : 0;
            } else if (value == '}') {
                if (depth == 0) {
                    return cursor;
                }
                --depth;
            } else if (value == ',' && depth == 0) {
                return cursor;
            }
        }
        ++cursor;
    }
    return cursor;
}

/**
 * 判断标识符是否属于组件表达式关键字
 *
 * @param text 标识符
 * @return 是返回 1
 */
static int is_component_keyword(const char* text) {
    return strcmp(text, "import") == 0 || strcmp(text, "function") == 0 ||
           strcmp(text, "async") == 0 || strcmp(text, "await") == 0 ||
           strcmp(text, "new") == 0 || strcmp(text, "defineAsyncComponent") == 0;
}

/**
 * 解析 component 字段值
 *
 * @param tokens 记号数组
 * @param cursor 当前下标
 * @param end 结束下标
 * @param imports 静态导入表
 * @param fields 路由对象字段
 */
static void parse_component_value(const ImpactRouteTokens* tokens, int* cursor, int end,
                                  const ImpactRouteImports* imports, RouteObjectFields* fields) {
    const int start = *cursor;
    const int value_end = skip_value(tokens, start, end);
    const char* first_ident = NULL;
    const char* vue_literal = NULL;
    const char* import_literal = NULL;
    const char* imported;
    int index;

    for (index = start; index < value_end; ++index) {
        const ImpactRouteToken* token = &tokens->items[index];

        if (index == start && token->kind == IMPACT_ROUTE_TOKEN_IDENT) {
            first_ident = token->text;
        } else if (token->kind == IMPACT_ROUTE_TOKEN_IDENT &&
                   strcmp(token->text, "import") == 0 && index + 2 < value_end &&
                   impact_route_token_is_punct(&tokens->items[index + 1], '(') &&
                   tokens->items[index + 2].kind == IMPACT_ROUTE_TOKEN_STRING) {
            import_literal = tokens->items[index + 2].text;
        } else if (token->kind == IMPACT_ROUTE_TOKEN_STRING && vue_literal == NULL &&
                   strstr(token->text, ".vue") != NULL) {
            vue_literal = token->text;
        }
    }
    *cursor = value_end;

    if (vue_literal != NULL) {
        copy_text(fields->specifier, sizeof(fields->specifier), vue_literal);
        return;
    }
    if (import_literal != NULL) {
        copy_text(fields->specifier, sizeof(fields->specifier), import_literal);
        return;
    }
    if (first_ident == NULL || is_component_keyword(first_ident)) {
        return;
    }
    imported = impact_route_import_find(imports, first_ident);
    copy_text(fields->specifier, sizeof(fields->specifier),
              imported != NULL ? imported : first_ident);
}

/**
 * 解析路由对象的单个键值字段
 *
 * @param tokens 记号数组
 * @param cursor 当前下标
 * @param end 结束下标
 * @param imports 静态导入表
 * @param fields 路由对象字段
 */
static void parse_object_field(const ImpactRouteTokens* tokens, int* cursor, int end,
                               const ImpactRouteImports* imports, RouteObjectFields* fields) {
    const ImpactRouteToken* key = &tokens->items[*cursor];
    int value_index;

    if (key->kind != IMPACT_ROUTE_TOKEN_IDENT && key->kind != IMPACT_ROUTE_TOKEN_STRING) {
        ++(*cursor);
        return;
    }
    value_index = *cursor + 1;
    if (value_index >= end || !impact_route_token_is_punct(&tokens->items[value_index], ':')) {
        ++(*cursor);
        return;
    }
    ++value_index;
    if (value_index >= end) {
        *cursor = end;
        return;
    }
    *cursor = value_index;

    if (strcmp(key->text, "path") == 0 &&
        tokens->items[value_index].kind == IMPACT_ROUTE_TOKEN_STRING) {
        copy_text(fields->path, sizeof(fields->path), tokens->items[value_index].text);
        *cursor = value_index + 1;
    } else if (strcmp(key->text, "name") == 0 &&
               tokens->items[value_index].kind == IMPACT_ROUTE_TOKEN_STRING) {
        copy_text(fields->name, sizeof(fields->name), tokens->items[value_index].text);
        *cursor = value_index + 1;
    } else if (strcmp(key->text, "component") == 0) {
        parse_component_value(tokens, cursor, end, imports, fields);
    } else if (strcmp(key->text, "children") == 0 &&
               impact_route_token_is_punct(&tokens->items[value_index], '[')) {
        const int close = impact_route_tokens_find_matching(tokens, value_index, end, '[', ']');

        if (close > value_index) {
            fields->children_start = value_index + 1;
            fields->children_end = close;
            *cursor = close + 1;
        } else {
            *cursor = end;
        }
    } else {
        *cursor = skip_value(tokens, value_index, end);
    }
}

/**
 * 解析路由对象字段集合
 *
 * @param tokens 记号数组
 * @param cursor 当前下标（位于 '{'）
 * @param end 结束下标
 * @param imports 静态导入表
 * @param fields 路由对象字段
 */
static void parse_object_fields(const ImpactRouteTokens* tokens, int* cursor, int end,
                                const ImpactRouteImports* imports, RouteObjectFields* fields) {
    memset(fields, 0, sizeof(*fields));
    fields->children_start = -1;
    fields->children_end = -1;
    if (*cursor >= end || !impact_route_token_is_punct(&tokens->items[*cursor], '{')) {
        return;
    }
    ++(*cursor);
    while (*cursor < end) {
        const ImpactRouteToken* token = &tokens->items[*cursor];

        if (impact_route_token_is_punct(token, '}')) {
            ++(*cursor);
            return;
        }
        if (impact_route_token_is_punct(token, ',')) {
            ++(*cursor);
            continue;
        }
        parse_object_field(tokens, cursor, end, imports, fields);
    }
}

/**
 * 拼接父子路由路径
 *
 * @param parent 父路径
 * @param child 子路径
 * @param out 输出缓冲区
 * @param capacity 容量
 */
static void combine_route_path(const char* parent, const char* child, char* out,
                               size_t capacity) {
    char combined[IMPACT_SCOPE_PATH_MAX + 1U];
    size_t used = 0U;
    int index;

    if (out == NULL || capacity == 0U) {
        return;
    }
    if (child != NULL && child[0] == '/') {
        copy_text(combined, sizeof(combined), child);
    } else {
        const char* base = parent != NULL ? parent : "";
        const char* tail = child != NULL ? child : "";
        const size_t base_length = strlen(base);

        if (base_length > 0U && tail[0] != '\0' && base[base_length - 1U] != '/') {
            (void)snprintf(combined, sizeof(combined), "%s/%s", base, tail);
        } else {
            (void)snprintf(combined, sizeof(combined), "%s%s", base, tail);
        }
    }
    out[0] = combined[0] == '/' ? '\0' : '/';
    used = combined[0] == '/' ? 0U : 1U;
    if (used == 1U) {
        out[1] = '\0';
    }
    for (index = 0; combined[index] != '\0' && used + 1U < capacity; ++index) {
        if (combined[index] == '/' && used > 0U && out[used - 1U] == '/') {
            continue;
        }
        out[used++] = combined[index];
    }
    out[used] = '\0';
    if (used == 0U) {
        copy_text(out, capacity, "/");
    }
}

/**
 * 解析单个路由对象
 *
 * @param tokens 记号数组
 * @param cursor 当前下标（位于 '{'）
 * @param end 结束下标
 * @param parent_path 父路由路径
 * @param imports 静态导入表
 * @param out 原始路由数组
 * @return 0 成功，-1 内存不足
 */
static int parse_route_object(const ImpactRouteTokens* tokens, int* cursor, int end,
                              const char* parent_path, const ImpactRouteImports* imports,
                              ImpactRawRoutes* out) {
    RouteObjectFields fields;
    char full_path[IMPACT_SCOPE_PATH_MAX + 1U];

    parse_object_fields(tokens, cursor, end, imports, &fields);
    combine_route_path(parent_path, fields.path, full_path, sizeof(full_path));
    if (fields.children_start >= 0) {
        if (impact_route_parse_array(tokens, fields.children_start, fields.children_end, full_path,
                                     imports, out) != 0) {
            return -1;
        }
    }
    if (fields.specifier[0] != '\0' && full_path[0] != '\0') {
        return impact_route_raw_add(out, fields.specifier, full_path, fields.name);
    }
    return 0;
}

/**
 * 解析路由对象数组区间
 *
 * @param tokens 记号数组
 * @param start 起始下标
 * @param end 结束下标（不含）
 * @param parent_path 父路由路径
 * @param imports 静态默认导入表
 * @param out 原始路由数组
 * @return 0 成功，-1 内存不足
 */
int impact_route_parse_array(const ImpactRouteTokens* tokens, int start, int end,
                             const char* parent_path, const ImpactRouteImports* imports,
                             ImpactRawRoutes* out) {
    int cursor = start;

    while (cursor < end) {
        if (impact_route_token_is_punct(&tokens->items[cursor], '{')) {
            if (parse_route_object(tokens, &cursor, end, parent_path, imports, out) != 0) {
                return -1;
            }
        } else {
            ++cursor;
        }
    }
    return 0;
}
