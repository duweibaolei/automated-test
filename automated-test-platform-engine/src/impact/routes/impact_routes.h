/**
 * @file impact_routes.h
 * 前端路由映射解析
 * <p>
 * 在影响分析阶段读取仓库内 Vue Router 配置，把组件文件映射为前端路由路径，
 * 并把可解析的前端页面范围回填为路由路径；解析失败或仓库无路由配置时保持原样。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_ROUTES_H
#define ATP_ENGINE_IMPACT_ROUTES_H

#include "impact_path_index.h"
#include "impact_repo.h"
#include "impact_result.h"

#ifdef __cplusplus
extern "C" {
#endif

/** 前端路由映射条目 */
typedef struct {
    char* component_path; /**< 组件仓库相对路径 */
    char* route_path;     /**< 完整路由路径 */
    char* route_name;     /**< 路由名称（可为空串） */
} ImpactRouteEntry;

/** 前端路由映射表 */
typedef struct {
    ImpactRouteEntry* entries; /**< 映射条目 */
    int count;                 /**< 数量 */
    int capacity;              /**< 容量 */
} ImpactRouteMap;

/**
 * 初始化路由映射表
 *
 * @param map 路由映射表
 */
void impact_route_map_init(ImpactRouteMap* map);

/**
 * 释放路由映射表
 *
 * @param map 路由映射表
 */
void impact_route_map_release(ImpactRouteMap* map);

/**
 * 构建仓库前端路由映射
 *
 * @param repo 仓库句柄
 * @param paths 仓库文件路径索引
 * @param map 输出路由映射表
 * @return 0 成功，-1 内存不足
 */
int impact_route_map_build(ImpactRepo* repo, const ImpactPathIndex* paths, ImpactRouteMap* map);

/**
 * 查找组件对应的路由条目
 *
 * @param map 路由映射表
 * @param component_path 组件仓库相对路径
 * @return 路由条目，未命中返回 NULL
 */
const ImpactRouteEntry* impact_route_map_find(const ImpactRouteMap* map,
                                              const char* component_path);

/**
 * 把前端页面范围的源码路径回填为路由路径
 *
 * @param builder 结果构建器
 * @param map 路由映射表
 * @return 0 成功，-1 内存不足
 */
int impact_route_map_apply(ImpactResultBuilder* builder, const ImpactRouteMap* map);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_ROUTES_H */
