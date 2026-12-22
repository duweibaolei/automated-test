/**
 * @file impact_route_resolve.c
 * 前端路由配置发现与组件路径解析实现
 * <p>
 * 负责筛选路由配置文件、把组件说明符解析为仓库相对路径，并把解析结果写入路由映射表。
 * 解析失败或路径无法定位时跳过该路由项，不影响主流程。
 * </p>
 *
 * @Author ByDWL
 */

#include "parse/impact_routes_internal.h"

#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "common/string/engine_string.h"
#include "impact_constants.h"
#include "impact_resolve_internal.h"

/**
 * 判断路径是否为脚本扩展名
 *
 * @param path 路径
 * @return 是返回 1
 */
static int has_script_extension(const char* path) {
    const char* dot = strrchr(path, '.');

    if (dot == NULL) {
        return 0;
    }
    return strcmp(dot, ".js") == 0 || strcmp(dot, ".ts") == 0 || strcmp(dot, ".mjs") == 0;
}

/**
 * 判断路径是否位于路由配置目录或是路由命名文件
 *
 * @param path 仓库相对路径
 * @return 是候选路由文件返回 1
 */
static int is_router_candidate(const char* path) {
    const char* base;
    const char* slash;
    const size_t length = strlen(path);

    if (!has_script_extension(path) || strstr(path, "node_modules/") != NULL) {
        return 0;
    }
    if (length > 5U && strcmp(path + length - 5U, ".d.ts") == 0) {
        return 0;
    }
    if (strstr(path, "/router/") != NULL || atp_starts_with(path, "router/") ||
        strstr(path, "/routes/") != NULL || atp_starts_with(path, "routes/")) {
        return 1;
    }
    slash = strrchr(path, '/');
    base = slash == NULL ? path : slash + 1;
    return atp_starts_with(base, "router.") || atp_starts_with(base, "routes.") ||
           atp_starts_with(base, "route.");
}

/**
 * 精确路径命中时输出仓库路径
 *
 * @param paths 路径索引
 * @param candidate 候选路径
 * @param out 输出缓冲区
 * @param capacity 容量
 * @return 命中返回 1
 */
static int accept_exact_path(const ImpactPathIndex* paths, const char* candidate, char* out,
                             size_t capacity) {
    if (impact_path_index_find(paths, candidate) < 0) {
        return 0;
    }
    if (out != NULL && capacity > 0U) {
        (void)snprintf(out, capacity, "%s", candidate);
    }
    return 1;
}

/**
 * 解析相对组件说明符
 *
 * @param paths 路径索引
 * @param router_path 路由配置文件路径
 * @param specifier 说明符
 * @param out 输出仓库相对路径
 * @param capacity 容量
 * @return 命中返回 1
 */
static int resolve_relative_component(const ImpactPathIndex* paths, const char* router_path,
                                      const char* specifier, char* out, size_t capacity) {
    char directory[IMPACT_PATH_CAPACITY];
    char joined[IMPACT_PATH_CAPACITY];
    char with_extension[IMPACT_PATH_CAPACITY];

    impact_resolve_copy_dirname(router_path, directory, sizeof(directory));
    (void)impact_resolve_join_and_normalize(directory, specifier, joined, sizeof(joined));
    if (accept_exact_path(paths, joined, out, capacity) != 0) {
        return 1;
    }
    (void)snprintf(with_extension, sizeof(with_extension), "%s.vue", joined);
    return accept_exact_path(paths, with_extension, out, capacity);
}

/**
 * 解析 @/ 或 ~/ 别名组件说明符
 *
 * @param paths 路径索引
 * @param router_path 路由配置文件路径
 * @param specifier 说明符
 * @param out 输出仓库相对路径
 * @param capacity 容量
 * @return 命中返回 1
 */
static int resolve_alias_component(const ImpactPathIndex* paths, const char* router_path,
                                   const char* specifier, char* out, size_t capacity) {
    const char* marker = strstr(router_path, "/src/");
    char normalized[IMPACT_PATH_CAPACITY];
    char joined[IMPACT_PATH_CAPACITY];
    int indices[1];
    int count;

    if (marker != NULL) {
        (void)snprintf(joined, sizeof(joined), "%.*s%s", (int)(marker - router_path) + 5,
                       router_path, specifier + 2U);
        (void)impact_resolve_join_and_normalize("", joined, normalized, sizeof(normalized));
        if (accept_exact_path(paths, normalized, out, capacity) != 0) {
            return 1;
        }
    }
    // 仓库布局无法确定 src 根时按唯一相对后缀兜底
    count = impact_resolve_unique_suffix(paths, specifier + 2U, indices, 0, 1);
    if (count > 0) {
        if (out != NULL && capacity > 0U) {
            (void)snprintf(out, capacity, "%s", paths->paths[indices[0]]);
        }
        return 1;
    }
    return 0;
}

/**
 * 解析组件说明符为仓库相对路径
 *
 * @param paths 路径索引
 * @param router_path 路由配置文件路径
 * @param specifier 组件说明符
 * @param out 输出仓库相对路径
 * @param capacity 容量
 * @return 命中返回 1
 */
static int resolve_component_path(const ImpactPathIndex* paths, const char* router_path,
                                  const char* specifier, char* out, size_t capacity) {
    if (specifier == NULL || specifier[0] == '\0') {
        return 0;
    }
    if (specifier[0] == '.') {
        return resolve_relative_component(paths, router_path, specifier, out, capacity);
    }
    if ((specifier[0] == '@' || specifier[0] == '~') && specifier[1] == '/') {
        return resolve_alias_component(paths, router_path, specifier, out, capacity);
    }
    return 0;
}

/**
 * 解析单个路由配置文件并写入映射
 *
 * @param map 路由映射表
 * @param paths 路径索引
 * @param router_path 路由配置文件路径
 * @param content 文件内容
 * @param size 文件长度
 * @return 0 成功，-1 内存不足
 */
static int parse_router_file(ImpactRouteMap* map, const ImpactPathIndex* paths,
                             const char* router_path, const char* content, size_t size) {
    ImpactRouteTokens tokens;
    ImpactRawRoutes routes;
    int result;
    int index;

    if (strstr(content, "path") == NULL || strstr(content, "component") == NULL) {
        return 0;
    }
    if (impact_route_lex(content, size, &tokens) != 0) {
        return -1;
    }
    result = impact_route_parse_routes(&tokens, &routes);
    if (result == 0) {
        for (index = 0; index < routes.count; ++index) {
            const ImpactRawRoute* route = &routes.items[index];
            char component_path[IMPACT_PATH_CAPACITY];

            if (resolve_component_path(paths, router_path, route->component_specifier,
                                       component_path, sizeof(component_path)) == 0) {
                continue;
            }
            if (impact_route_map_add(map, component_path, route->route_path,
                                     route->route_name) != 0) {
                result = -1;
                break;
            }
        }
    }
    impact_raw_routes_release(&routes);
    impact_route_tokens_release(&tokens);
    return result;
}

/**
 * 构建仓库前端路由映射
 *
 * @param repo 仓库句柄
 * @param paths 仓库文件路径索引
 * @param map 输出路由映射表
 * @return 0 成功，-1 内存不足
 */
int impact_route_map_build(ImpactRepo* repo, const ImpactPathIndex* paths, ImpactRouteMap* map) {
    int cursor;
    int parsed_files = 0;

    if (map == NULL) {
        return 0;
    }
    impact_route_map_init(map);
    if (repo == NULL || paths == NULL) {
        return 0;
    }
    for (cursor = 0; cursor < paths->count && parsed_files < IMPACT_MAX_ROUTER_FILES; ++cursor) {
        const char* path = impact_path_index_get(paths, cursor);
        char* content = NULL;
        size_t size = 0U;
        int result;

        if (!is_router_candidate(path)) {
            continue;
        }
        if (impact_repo_read_file(repo, path, &content, &size) != 0) {
            continue;
        }
        ++parsed_files;
        result = parse_router_file(map, paths, path, content, size);
        free(content);
        if (result != 0) {
            impact_route_map_release(map);
            return -1;
        }
    }
    return 0;
}
