/**
 * @file engine_operations.h
 * 引擎统一调度操作契约
 * <p>
 * 定义可被统一调度入口分发的业务操作、请求结构、模块描述与生命周期钩子。
 * 业务模块只依赖本契约与自身业务接口，不依赖其他业务模块。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_RUNTIME_ENGINE_OPERATIONS_H
#define ATP_ENGINE_RUNTIME_ENGINE_OPERATIONS_H

#include <stddef.h>

#include "types/branch_types.h"
#include "types/cancel_types.h"
#include "types/diff_types.h"
#include "types/health_types.h"
#include "types/impact_types.h"

#ifdef __cplusplus
extern "C" {
#endif

/** 引擎业务操作标识 */
typedef enum EngineOperation {
  ENGINE_OP_DIFF_COMPUTE = 1,   /**< 计算代码差异 */
  ENGINE_OP_IMPACT_ANALYZE = 2, /**< 分析变更影响范围 */
  ENGINE_OP_BRANCH_LIST = 3,    /**< 枚举远端分支 */
  ENGINE_OP_HEALTH_CHECK = 4    /**< 健康检查 */
} EngineOperation;

/** 差异计算请求 */
typedef struct EngineDiffRequest {
  long long repo_id;                   /**< 仓库 ID */
  const char *repo_url;                /**< 仓库 URL */
  const char *branch;                  /**< 分支名称 */
  const char *start_commit;            /**< 起始提交 */
  const char *end_commit;              /**< 结束提交 */
  const char *credential_type;         /**< 凭证类型 */
  const char *credential_key;          /**< 凭证密钥 */
  const AtpCancelToken *cancel_token;  /**< 取消令牌，可为 NULL */
} EngineDiffRequest;

/** 影响分析请求 */
typedef struct EngineImpactRequest {
  long long repo_id;                          /**< 仓库 ID */
  const char *repo_url;                       /**< 仓库 URL */
  const char *branch;                         /**< 分支名称 */
  const char *end_commit;                     /**< 结束提交，可为 NULL */
  const ImpactChangedFile *changed_files;     /**< 变更文件列表 */
  int changed_file_count;                     /**< 变更文件数量 */
  const char *credential_type;                /**< 凭证类型 */
  const char *credential_key;                 /**< 凭证密钥 */
  const AtpCancelToken *cancel_token;         /**< 取消令牌，可为 NULL */
} EngineImpactRequest;

/** 分支枚举请求 */
typedef struct EngineBranchRequest {
  const char *repo_url;         /**< 仓库 URL */
  const char *credential_type;  /**< 凭证类型 */
  const char *credential_key;   /**< 凭证密钥 */
} EngineBranchRequest;

/** 健康检查请求 */
typedef struct EngineHealthRequest {
  int reserved; /**< 预留字段，当前无参数 */
} EngineHealthRequest;

/**
 * 操作处理函数
 *
 * @param request 对应操作的请求结构指针
 * @param result 对应操作的结果结构指针，由处理函数填充
 * @return 0 已处理（业务错误通过结果结构返回），非 0 调度失败
 */
typedef int (*EngineOperationHandler)(const void *request, void *result);

/** 操作与处理函数绑定项 */
typedef struct EngineOperationBinding {
  EngineOperation operation;     /**< 操作标识 */
  EngineOperationHandler handler; /**< 处理函数 */
} EngineOperationBinding;

/** 业务模块描述 */
typedef struct EngineModule {
  const char *name;                            /**< 模块唯一名称 */
  int (*initialize)(void);                     /**< 初始化钩子，可为 NULL */
  void (*shutdown)(void);                      /**< 关闭钩子，可为 NULL */
  const EngineOperationBinding *operations;    /**< 操作绑定数组 */
  size_t operation_count;                      /**< 操作数量 */
} EngineModule;

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_RUNTIME_ENGINE_OPERATIONS_H */
