/**
 * @file impact_constants.h
 * 影响分析模块内部共享常量集中声明。
 * <p>
 * impact 模块各子文件（analyzer / parser / repo / result / changed_entries /
 * impacted_entries / extract_* / resolver 等）共同使用的阈值上限、业务编码常量
 * 和字段长度上限统一在这里定义，避免各文件独立维护同值常量。
 * </p>
 * <p>
 * 跨模块共享的常量（缓冲区大小、Git 引用前缀、布尔开关、补丁预算）已集中在
 * common/engine_constants.h；本文件只声明 impact 域内专用的业务常量。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_CONSTANTS_H
#define ATP_ENGINE_IMPACT_CONSTANTS_H

#include "../common/engine_constants.h"

#ifdef __cplusplus
extern "C" {
#endif

/* ============================
 * 影响分析阈值上限
 * ============================ */

/** 反向闭包最大深度 */
#define IMPACT_MAX_DEPTH            3

/** 反向闭包最大节点数 */
#define IMPACT_MAX_CLOSURE          500

/** 单次请求变更文件上限 */
#define IMPACT_MAX_CHANGED          500

/** 仓库文件数量上限 */
#define IMPACT_MAX_FILES            5000

/** 单文件解析大小上限（字节） */
#define IMPACT_MAX_FILE_BYTES       (512U * 1024U)

/** 修订回退策略最大尝试次数 */
#define IMPACT_MAX_REVISION_ATTEMPTS 4

/** 路径索引容量上限 */
#define IMPACT_PATH_CAPACITY        ATP_BUFFER_SIZE_MEDIUM

/** 向上遍历父节点最大深度（用于 TS/JS script_statement 定位） */
#define IMPACT_EXTRACT_MAX_PARENT_DEPTH 5

/** 路径段解析的最大段数上限（impact_resolve_path 路径规范化使用） */
#define IMPACT_PATH_MAX_SEGMENTS 128

/** impact 模块动态数组初始容量（名称/符号/依赖/影响条目统一） */
#define IMPACT_ARRAY_INITIAL_CAPACITY 16


/** 路径索引动态数组初始容量（独立，因路径索引预期条目更多） */
#define IMPACT_PATH_INDEX_INITIAL_CAPACITY 128

/** 单文件依赖数量上限 */
#define IMPACT_MAX_DEPENDENCIES     200

/** 单文件符号数量上限 */
#define IMPACT_MAX_SYMBOLS          200

/** 单次查询最大捕获数 */
#define IMPACT_QUERY_CAPTURE_LIMIT  64U

/** 单条说明符最多解析目标数 */
#define IMPACT_MAX_RESOLVED_TARGETS 32

/** 单个变更文件输出的符号上限 */
#define IMPACT_MAX_SYMBOLS_PER_FILE 30

/** 变更文件条目关联文件上限 */
#define IMPACT_MAX_DIRECT_PER_CHANGED 50

/** 受影响文件条目关联文件上限 */
#define IMPACT_MAX_DIRECT_PER_IMPACTED 20

/** 单条影响关联文件上限 */
#define IMPACT_MAX_RELATED_FILES    50

/** 结果条目总数上限 */
#define IMPACT_MAX_IMPACTS          300

/** 单个仓库最多解析的前端路由配置文件数 */
#define IMPACT_MAX_ROUTER_FILES     8

/** 前端路由映射条目上限 */
#define IMPACT_MAX_ROUTE_ENTRIES    128

/** 单个路由配置文件的词法记号上限 */
#define IMPACT_MAX_ROUTE_TOKENS     16384

/* ============================
 * Scope 字段长度上限
 * ============================ */

/** scope_type 字段最大长度（需留 \0，值为 31） */
#define IMPACT_SCOPE_TYPE_MAX       31

/** scope_name 字段最大长度（需留 \0，值为 255） */
#define IMPACT_SCOPE_NAME_MAX       255

/** scope_path 字段最大长度（需留 \0，值为 511） */
#define IMPACT_SCOPE_PATH_MAX       (ATP_BUFFER_SIZE_SMALL - 1)

/** impact_kind 字段最大长度（需留 \0，值为 31） */
#define IMPACT_IMPACT_KIND_MAX     31

/** evidence 字段最大长度（需留 \0，值为 511） */
#define IMPACT_EVIDENCE_MAX        (ATP_BUFFER_SIZE_SMALL - 1)

/* ============================
 * Impact 类型编码常量
 * ============================ */

/** 符号级影响 */
#define IMPACT_KIND_SYMBOL              "symbol"

/** 变更符号影响 */
#define IMPACT_KIND_CHANGED_SYMBOL      "changed_symbol"

/** 变更文件影响 */
#define IMPACT_KIND_CHANGED_FILE        "changed_file"

/** 直接依赖方 */
#define IMPACT_KIND_DIRECT_DEPENDENT    "direct_dependent"

/** 传递依赖方 */
#define IMPACT_KIND_TRANSITIVE_DEPENDENT "transitive_dependent"

/* ============================
 * Scope 类型编码常量
 * ============================ */

/** 后端服务（默认） */
#define IMPACT_SCOPE_BACKEND_SERVICE    "backend_service"

/** 数据库表/迁移 */
#define IMPACT_SCOPE_DATABASE_TABLE     "database_table"

/** 前端组件 */
#define IMPACT_SCOPE_FRONTEND_COMPONENT "frontend_component"

/** 前端页面 */
#define IMPACT_SCOPE_FRONTEND_PAGE      "frontend_page"

/** 后端 API（Controller/Endpoint 等） */
#define IMPACT_SCOPE_BACKEND_API        "backend_api"

/* ============================
 * Scope 类型路径匹配片段
 * ============================ */

#define IMPACT_PATH_PATTERN_SQL         ".sql"
#define IMPACT_PATH_PATTERN_DATABASE    "database/"
#define IMPACT_PATH_PATTERN_DB_MIGRATE  "db/migration"
#define IMPACT_PATH_PATTERN_VUE         ".vue"
#define IMPACT_PATH_PATTERN_COMPONENTS  "/components/"
#define IMPACT_PATH_PATTERN_WEB_COMPONENTS "web/src/components/"
#define IMPACT_PATH_PATTERN_WEB         "web/"
#define IMPACT_PATH_PATTERN_WEB_INNER   "/web/"
#define IMPACT_PATH_PATTERN_FRONTEND    "frontend/"
#define IMPACT_PATH_PATTERN_FRONTEND_INNER "/frontend/"
#define IMPACT_PATH_PATTERN_VIEWS       "/views/"
#define IMPACT_PATH_PATTERN_PAGES       "/pages/"
#define IMPACT_PATH_PATTERN_CONTROLLER  "Controller.java"
#define IMPACT_PATH_PATTERN_RESOURCE    "Resource.java"
#define IMPACT_PATH_PATTERN_ENDPOINT    "Endpoint.java"
#define IMPACT_PATH_PATTERN_API_INNER   "/controller/"

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_CONSTANTS_H */
