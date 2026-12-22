/**
 * @file impact_route_map.c
 * 前端路由映射表维护与影响范围回填实现
 * <p>
 * 负责路由映射条目的增删查，以及把影响结果中 frontend_page 条目的源码路径
 * 回填为前端路由路径并在依据中保留源码路径与路由说明。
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

/**
 * 初始化路由映射表
 *
 * @param map 路由映射表
 */
void impact_route_map_init(ImpactRouteMap* map) {
    if (map == NULL) {
        return;
    }
    map->entries = NULL;
    map->count = 0;
    map->capacity = 0;
}

/**
 * 释放路由映射表
 *
 * @param map 路由映射表
 */
void impact_route_map_release(ImpactRouteMap* map) {
    int index;

    if (map == NULL) {
        return;
    }
    for (index = 0; index < map->count; ++index) {
        free(map->entries[index].component_path);
        free(map->entries[index].route_path);
        free(map->entries[index].route_name);
    }
    free(map->entries);
    impact_route_map_init(map);
}

/**
 * 查找组件对应的路由条目
 *
 * @param map 路由映射表
 * @param component_path 组件仓库相对路径
 * @return 路由条目，未命中返回 NULL
 */
const ImpactRouteEntry* impact_route_map_find(const ImpactRouteMap* map,
                                              const char* component_path) {
    int index;

    if (map == NULL || component_path == NULL) {
        return NULL;
    }
    for (index = 0; index < map->count; ++index) {
        if (strcmp(map->entries[index].component_path, component_path) == 0) {
            return &map->entries[index];
        }
    }
    return NULL;
}

/**
 * 追加路由映射条目（同一组件只保留首次映射）
 *
 * @param map 路由映射表
 * @param component_path 组件仓库相对路径
 * @param route_path 路由路径
 * @param route_name 路由名称
 * @return 0 成功，-1 内存不足
 */
int impact_route_map_add(ImpactRouteMap* map, const char* component_path, const char* route_path,
                         const char* route_name) {
    ImpactRouteEntry entry;
    ImpactRouteEntry* grown;

    if (map == NULL || component_path == NULL || route_path == NULL ||
        map->count >= IMPACT_MAX_ROUTE_ENTRIES ||
        impact_route_map_find(map, component_path) != NULL) {
        return 0;
    }
    memset(&entry, 0, sizeof(entry));
    entry.component_path = atp_strdup_limited(component_path, IMPACT_SCOPE_PATH_MAX);
    entry.route_path = atp_strdup_limited(route_path, IMPACT_SCOPE_PATH_MAX);
    entry.route_name = atp_strdup_limited(route_name != NULL ? route_name : "",
                                          IMPACT_SCOPE_NAME_MAX);
    if (entry.component_path == NULL || entry.route_path == NULL || entry.route_name == NULL) {
        free(entry.component_path);
        free(entry.route_path);
        free(entry.route_name);
        return -1;
    }
    if (map->count == map->capacity) {
        const int next = map->capacity == 0 ? IMPACT_ARRAY_INITIAL_CAPACITY : map->capacity * 2;

        grown = (ImpactRouteEntry*)realloc(map->entries, (size_t)next * sizeof(ImpactRouteEntry));
        if (grown == NULL) {
            free(entry.component_path);
            free(entry.route_path);
            free(entry.route_name);
            return -1;
        }
        map->entries = grown;
        map->capacity = next;
    }
    map->entries[map->count] = entry;
    ++map->count;
    return 0;
}

/**
 * 追加路由依据到 evidence
 *
 * @param entry 影响条目
 * @param route_path 路由路径
 * @return 0 成功，-1 内存不足
 */
static int append_route_evidence(ScopeImpact* entry, const char* route_path) {
    char buffer[IMPACT_EVIDENCE_MAX + 1U];
    char* copy;

    if (entry->evidence != NULL && strstr(entry->evidence, route_path) != NULL) {
        return 0;
    }
    (void)snprintf(buffer, sizeof(buffer), "%s（前端路由：%s）",
                   entry->evidence != NULL ? entry->evidence : "", route_path);
    copy = atp_strdup_limited(buffer, IMPACT_EVIDENCE_MAX);
    if (copy == NULL) {
        return -1;
    }
    free(entry->evidence);
    entry->evidence = copy;
    return 0;
}

/**
 * 把单条前端页面范围回填为路由路径
 *
 * @param entry 影响条目
 * @param route 路由条目
 * @return 0 成功，-1 内存不足
 */
static int apply_route_entry(ScopeImpact* entry, const ImpactRouteEntry* route) {
    char* replacement;

    if (route->route_path == NULL || route->route_path[0] == '\0') {
        return 0;
    }
    replacement = atp_strdup_limited(route->route_path, IMPACT_SCOPE_PATH_MAX);
    if (replacement == NULL) {
        return -1;
    }
    free(entry->scope_path);
    entry->scope_path = replacement;
    return append_route_evidence(entry, route->route_path);
}

/**
 * 把前端页面范围的源码路径回填为路由路径
 *
 * @param builder 结果构建器
 * @param map 路由映射表
 * @return 0 成功，-1 内存不足
 */
int impact_route_map_apply(ImpactResultBuilder* builder, const ImpactRouteMap* map) {
    int index;

    if (builder == NULL || map == NULL || map->count == 0) {
        return 0;
    }
    for (index = 0; index < builder->count; ++index) {
        ScopeImpact* entry = &builder->impacts[index];
        const ImpactRouteEntry* route;

        if (entry->scope_type == NULL ||
            strcmp(entry->scope_type, IMPACT_SCOPE_FRONTEND_PAGE) != 0) {
            continue;
        }
        route = impact_route_map_find(map, entry->scope_path);
        if (route == NULL) {
            continue;
        }
        if (apply_route_entry(entry, route) != 0) {
            return -1;
        }
    }
    return 0;
}
