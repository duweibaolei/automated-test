/**
 * @file impact_route_parser.c
 * 前端路由配置入口解析实现
 * <p>
 * 负责收集静态默认导入、定位 routes 数组并维护原始路由项数组；
 * 路由对象字段与 children 嵌套解析在 impact_route_objects.c 中完成。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_routes_internal.h"

#include <stdlib.h>
#include <string.h>

#include "common/string/engine_string.h"

/**
 * 判断记号是否为指定标点
 *
 * @param token 记号
 * @param value 标点字符
 * @return 是返回 1
 */
int impact_route_token_is_punct(const ImpactRouteToken* token, char value) {
    return token != NULL && token->kind == IMPACT_ROUTE_TOKEN_PUNCT &&
           token->text[0] == value && token->text[1] == '\0';
}

/**
 * 释放静态导入表
 *
 * @param imports 导入表
 */
static void import_map_release(ImpactRouteImports* imports) {
    int index;

    if (imports == NULL) {
        return;
    }
    for (index = 0; index < imports->count; ++index) {
        free(imports->items[index].name);
        free(imports->items[index].specifier);
    }
    free(imports->items);
    imports->items = NULL;
    imports->count = 0;
    imports->capacity = 0;
}

/**
 * 追加静态导入绑定
 *
 * @param imports 导入表
 * @param name 本地标识符
 * @param specifier 说明符
 * @return 0 成功，-1 内存不足
 */
static int import_map_add(ImpactRouteImports* imports, const char* name, const char* specifier) {
    int index;
    ImpactRouteImport binding;
    ImpactRouteImport* grown;

    for (index = 0; index < imports->count; ++index) {
        if (strcmp(imports->items[index].name, name) == 0) {
            return 0;
        }
    }
    binding.name = atp_strdup(name);
    binding.specifier = atp_strdup(specifier);
    if (binding.name == NULL || binding.specifier == NULL) {
        free(binding.name);
        free(binding.specifier);
        return -1;
    }
    if (imports->count == imports->capacity) {
        const int next = imports->capacity == 0 ? IMPACT_ARRAY_INITIAL_CAPACITY : imports->capacity * 2;

        grown = (ImpactRouteImport*)realloc(imports->items,
                                            (size_t)next * sizeof(ImpactRouteImport));
        if (grown == NULL) {
            free(binding.name);
            free(binding.specifier);
            return -1;
        }
        imports->items = grown;
        imports->capacity = next;
    }
    imports->items[imports->count] = binding;
    ++imports->count;
    return 0;
}

/**
 * 查找静态导入说明符
 *
 * @param imports 静态默认导入表
 * @param name 本地标识符
 * @return 说明符，未找到返回 NULL
 */
const char* impact_route_import_find(const ImpactRouteImports* imports, const char* name) {
    int index;

    if (imports == NULL || name == NULL) {
        return NULL;
    }
    for (index = 0; index < imports->count; ++index) {
        if (strcmp(imports->items[index].name, name) == 0) {
            return imports->items[index].specifier;
        }
    }
    return NULL;
}

/**
 * 解析单条 import 语句的默认绑定
 *
 * @param tokens 记号数组
 * @param start import 关键字下标
 * @param imports 导入表
 * @return 0 成功，-1 内存不足
 */
static int collect_one_import(const ImpactRouteTokens* tokens, int start,
                              ImpactRouteImports* imports) {
    int cursor;

    if (start + 1 >= tokens->count ||
        tokens->items[start + 1].kind != IMPACT_ROUTE_TOKEN_IDENT) {
        return 0;
    }
    for (cursor = start + 2; cursor + 1 < tokens->count && cursor < start + 24; ++cursor) {
        const ImpactRouteToken* token = &tokens->items[cursor];

        if (impact_route_token_is_punct(token, ';')) {
            return 0;
        }
        if (token->kind == IMPACT_ROUTE_TOKEN_IDENT && strcmp(token->text, "from") == 0 &&
            tokens->items[cursor + 1].kind == IMPACT_ROUTE_TOKEN_STRING) {
            return import_map_add(imports, tokens->items[start + 1].text,
                                  tokens->items[cursor + 1].text);
        }
    }
    return 0;
}

/**
 * 收集文件内全部静态默认导入
 *
 * @param tokens 记号数组
 * @param imports 导入表
 * @return 0 成功，-1 内存不足
 */
static int collect_imports(const ImpactRouteTokens* tokens, ImpactRouteImports* imports) {
    int index;

    for (index = 0; index < tokens->count; ++index) {
        const ImpactRouteToken* token = &tokens->items[index];

        if (token->kind == IMPACT_ROUTE_TOKEN_IDENT && strcmp(token->text, "import") == 0 &&
            collect_one_import(tokens, index, imports) != 0) {
            return -1;
        }
    }
    return 0;
}

/**
 * 初始化原始路由数组
 *
 * @param routes 原始路由数组
 */
void impact_raw_routes_init(ImpactRawRoutes* routes) {
    if (routes == NULL) {
        return;
    }
    routes->items = NULL;
    routes->count = 0;
    routes->capacity = 0;
}

/**
 * 释放原始路由数组
 *
 * @param routes 原始路由数组
 */
void impact_raw_routes_release(ImpactRawRoutes* routes) {
    int index;

    if (routes == NULL) {
        return;
    }
    for (index = 0; index < routes->count; ++index) {
        free(routes->items[index].component_specifier);
        free(routes->items[index].route_path);
        free(routes->items[index].route_name);
    }
    free(routes->items);
    impact_raw_routes_init(routes);
}

/**
 * 追加原始路由项
 *
 * @param routes 原始路由数组
 * @param specifier 组件说明符
 * @param route_path 完整路由路径
 * @param route_name 路由名称（可为 NULL）
 * @return 0 成功，-1 内存不足
 */
int impact_route_raw_add(ImpactRawRoutes* routes, const char* specifier, const char* route_path,
                         const char* route_name) {
    int index;
    ImpactRawRoute route;
    ImpactRawRoute* grown;

    if (routes->count >= IMPACT_MAX_ROUTE_ENTRIES) {
        return 0;
    }
    for (index = 0; index < routes->count; ++index) {
        if (strcmp(routes->items[index].component_specifier, specifier) == 0 &&
            strcmp(routes->items[index].route_path, route_path) == 0) {
            return 0;
        }
    }
    memset(&route, 0, sizeof(route));
    route.component_specifier = atp_strdup_limited(specifier, IMPACT_SCOPE_PATH_MAX);
    route.route_path = atp_strdup_limited(route_path, IMPACT_SCOPE_PATH_MAX);
    route.route_name = atp_strdup_limited(route_name != NULL ? route_name : "",
                                          IMPACT_SCOPE_NAME_MAX);
    if (route.component_specifier == NULL || route.route_path == NULL ||
        route.route_name == NULL) {
        free(route.component_specifier);
        free(route.route_path);
        free(route.route_name);
        return -1;
    }
    if (routes->count == routes->capacity) {
        const int next = routes->capacity == 0 ? IMPACT_ARRAY_INITIAL_CAPACITY : routes->capacity * 2;

        grown = (ImpactRawRoute*)realloc(routes->items, (size_t)next * sizeof(ImpactRawRoute));
        if (grown == NULL) {
            free(route.component_specifier);
            free(route.route_path);
            free(route.route_name);
            return -1;
        }
        routes->items = grown;
        routes->capacity = next;
    }
    routes->items[routes->count] = route;
    ++routes->count;
    return 0;
}

/**
 * 查找成对括号位置
 *
 * @param tokens 记号数组
 * @param start 起点下标
 * @param end 结束下标（不含）
 * @param open 开括号
 * @param close 闭括号
 * @return 闭括号下标，未找到返回 -1
 */
int impact_route_tokens_find_matching(const ImpactRouteTokens* tokens, int start, int end,
                                      char open, char close) {
    int depth = 0;
    int index;

    for (index = start; index < end; ++index) {
        if (impact_route_token_is_punct(&tokens->items[index], open)) {
            ++depth;
        } else if (impact_route_token_is_punct(&tokens->items[index], close)) {
            --depth;
            if (depth == 0) {
                return index;
            }
        }
    }
    return -1;
}

/**
 * 判断标识符是否包含 routes 片段（兼容 constantRoutes/asyncRoutes 等命名）
 *
 * @param text 标识符
 * @return 包含返回 1
 */
static int ident_is_routes(const char* text) {
    char lowered[128];
    size_t index = 0U;

    while (index + 1U < sizeof(lowered) && text[index] != '\0') {
        char value = text[index];

        if (value >= 'A' && value <= 'Z') {
            value = (char)(value - 'A' + 'a');
        }
        lowered[index] = value;
        ++index;
    }
    lowered[index] = '\0';
    return strstr(lowered, "routes") != NULL ? 1 : 0;
}

/**
 * 查找并解析全部 routes 数组赋值或属性
 *
 * @param tokens 记号数组
 * @param imports 静态导入表
 * @param out 原始路由数组
 * @return 0 成功，-1 内存不足
 */
static int parse_route_arrays(const ImpactRouteTokens* tokens, const ImpactRouteImports* imports,
                              ImpactRawRoutes* out) {
    int index;

    for (index = 0; index + 2 < tokens->count; ++index) {
        const ImpactRouteToken* name = &tokens->items[index];

        if (name->kind != IMPACT_ROUTE_TOKEN_IDENT || !ident_is_routes(name->text)) {
            continue;
        }
        if (!impact_route_token_is_punct(&tokens->items[index + 1], '=') &&
            !impact_route_token_is_punct(&tokens->items[index + 1], ':')) {
            continue;
        }
        if (!impact_route_token_is_punct(&tokens->items[index + 2], '[')) {
            continue;
        }
        {
            const int close = impact_route_tokens_find_matching(tokens, index + 2,
                                                                tokens->count, '[', ']');

            if (close < 0) {
                continue;
            }
            if (impact_route_parse_array(tokens, index + 3, close, "", imports, out) != 0) {
                return -1;
            }
            index = close;
        }
    }
    return 0;
}

/**
 * 从记号流中解析路由定义
 *
 * @param tokens 记号数组
 * @param out 输出原始路由数组
 * @return 0 成功，-1 内存不足
 */
int impact_route_parse_routes(const ImpactRouteTokens* tokens, ImpactRawRoutes* out) {
    ImpactRouteImports imports;
    int result;

    if (out == NULL) {
        return 0;
    }
    impact_raw_routes_init(out);
    if (tokens == NULL || tokens->count == 0) {
        return 0;
    }
    memset(&imports, 0, sizeof(imports));
    result = collect_imports(tokens, &imports);
    if (result == 0) {
        result = parse_route_arrays(tokens, &imports, out);
    }
    import_map_release(&imports);
    if (result != 0) {
        impact_raw_routes_release(out);
        return -1;
    }
    return 0;
}
