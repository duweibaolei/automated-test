/**
 * @file impact_routes_internal.h
 * 前端路由解析内部接口
 * <p>
 * 供词法分析、路由配置解析与仓库路径映射三个子模块共享的类型与函数声明，
 * 不对外暴露。所有字符串由本模块分配，统一通过对应 release 接口释放。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_ROUTES_INTERNAL_H
#define ATP_ENGINE_IMPACT_ROUTES_INTERNAL_H

#include <stddef.h>

#include "../../impact_constants.h"
#include "../impact_routes.h"

#ifdef __cplusplus
extern "C" {
#endif

/** 词法记号种类 */
typedef enum {
    IMPACT_ROUTE_TOKEN_IDENT = 0, /**< 标识符或关键字 */
    IMPACT_ROUTE_TOKEN_STRING,    /**< 字符串字面量（不含引号） */
    IMPACT_ROUTE_TOKEN_PUNCT      /**< 标点符号 */
} ImpactRouteTokenKind;

/** 词法记号 */
typedef struct {
    ImpactRouteTokenKind kind; /**< 记号种类 */
    char* text;                /**< 动态分配的文本 */
} ImpactRouteToken;

/** 词法记号数组 */
typedef struct {
    ImpactRouteToken* items; /**< 记号数组 */
    int count;               /**< 数量 */
    int capacity;            /**< 容量 */
} ImpactRouteTokens;

/** 静态默认导入绑定 */
typedef struct {
    char* name;      /**< 本地标识符 */
    char* specifier; /**< 导入说明符 */
} ImpactRouteImport;

/** 静态默认导入表 */
typedef struct {
    ImpactRouteImport* items; /**< 绑定数组 */
    int count;                /**< 数量 */
    int capacity;             /**< 容量 */
} ImpactRouteImports;

/** 解析出的原始路由项（组件说明符尚未映射为仓库路径） */
typedef struct {
    char* component_specifier; /**< 组件说明符或静态导入标识符 */
    char* route_path;          /**< 完整路由路径 */
    char* route_name;          /**< 路由名称，可为空串 */
} ImpactRawRoute;

/** 原始路由项数组 */
typedef struct {
    ImpactRawRoute* items; /**< 路由项数组 */
    int count;             /**< 数量 */
    int capacity;          /**< 容量 */
} ImpactRawRoutes;

/**
 * 初始化记号数组
 *
 * @param tokens 记号数组
 */
void impact_route_tokens_init(ImpactRouteTokens* tokens);

/**
 * 释放记号数组
 *
 * @param tokens 记号数组
 */
void impact_route_tokens_release(ImpactRouteTokens* tokens);

/**
 * 把路由配置文本切分为记号
 *
 * @param content 文本内容
 * @param size 文本长度
 * @param out 输出记号数组
 * @return 0 成功，-1 内存不足
 */
int impact_route_lex(const char* content, size_t size, ImpactRouteTokens* out);

/**
 * 初始化原始路由数组
 *
 * @param routes 原始路由数组
 */
void impact_raw_routes_init(ImpactRawRoutes* routes);

/**
 * 释放原始路由数组
 *
 * @param routes 原始路由数组
 */
void impact_raw_routes_release(ImpactRawRoutes* routes);

/**
 * 从记号流中解析路由定义
 *
 * @param tokens 记号数组
 * @param out 输出原始路由数组
 * @return 0 成功，-1 内存不足
 */
int impact_route_parse_routes(const ImpactRouteTokens* tokens, ImpactRawRoutes* out);

/**
 * 判断记号是否为指定标点
 *
 * @param token 记号
 * @param value 标点字符
 * @return 是返回 1
 */
int impact_route_token_is_punct(const ImpactRouteToken* token, char value);

/**
 * 查找成对括号的闭合位置
 *
 * @param tokens 记号数组
 * @param start 起点下标
 * @param end 结束下标（不含）
 * @param open 开括号
 * @param close 闭括号
 * @return 闭括号下标，未找到返回 -1
 */
int impact_route_tokens_find_matching(const ImpactRouteTokens* tokens, int start, int end,
                                      char open, char close);

/**
 * 查找静态导入说明符
 *
 * @param imports 静态默认导入表
 * @param name 本地标识符
 * @return 说明符，未找到返回 NULL
 */
const char* impact_route_import_find(const ImpactRouteImports* imports, const char* name);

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
                         const char* route_name);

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
                             ImpactRawRoutes* out);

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
                         const char* route_name);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_ROUTES_INTERNAL_H */
