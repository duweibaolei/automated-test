/**
 * @file engine_runtime.h
 * 引擎统一调度入口
 * <p>
 * 提供模块注册、生命周期管理与按操作标识分发能力；默认运行时在组合根
 * 注册 diff、impact、branch、health 四个独立业务模块，调用方只面向本入口。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_RUNTIME_ENGINE_RUNTIME_H
#define ATP_ENGINE_RUNTIME_ENGINE_RUNTIME_H

#include "runtime/engine_operations.h"

#ifdef __cplusplus
extern "C" {
#endif

/** 单个运行时最多注册的模块数 */
#define ENGINE_RUNTIME_MAX_MODULES 8

/** 默认模块数量 */
#define ENGINE_RUNTIME_DEFAULT_MODULE_COUNT 4

/**
 * 引擎运行时
 * <p>
 * 保存已注册模块描述与初始化状态；dispatch 只读模块表，可并发调用。
 * </p>
 */
typedef struct EngineRuntime {
  const EngineModule *modules[ENGINE_RUNTIME_MAX_MODULES]; /**< 模块描述表 */
  size_t module_count;                                     /**< 已注册模块数 */
  int initialized;                                         /**< 是否已执行初始化 */
} EngineRuntime;

/**
 * 初始化空运行时
 *
 * @param runtime 运行时
 */
void engine_runtime_init(EngineRuntime *runtime);

/**
 * 注册业务模块
 * <p>
 * 拒绝空模块、空名称、空操作表、名称重复、同模块内操作重复与跨模块操作重复；
 * 注册仅登记描述，不触发模块初始化钩子。
 * </p>
 *
 * @param runtime 运行时
 * @param module 模块描述
 * @return 0 成功，-1 参数非法、重复或容量已满
 */
int engine_runtime_register_module(EngineRuntime *runtime, const EngineModule *module);

/**
 * 执行全部模块的初始化钩子
 *
 * @param runtime 运行时
 * @return 0 成功，-1 参数非法或某个模块初始化失败
 */
int engine_runtime_initialize(EngineRuntime *runtime);

/**
 * 按注册逆序执行关闭钩子并复位初始化状态
 *
 * @param runtime 运行时
 */
void engine_runtime_shutdown(EngineRuntime *runtime);

/**
 * 判断运行时是否注册了指定操作
 *
 * @param runtime 运行时
 * @param operation 操作标识
 * @return 已注册返回 1，否则返回 0
 */
int engine_runtime_has_operation(const EngineRuntime *runtime, EngineOperation operation);

/**
 * 按操作标识统一分发请求
 *
 * @param runtime 运行时
 * @param operation 操作标识
 * @param request 操作请求结构指针
 * @param result 操作结果结构指针
 * @return 0 已处理，-1 未注册操作、参数非法或处理函数返回非 0
 */
int engine_runtime_dispatch(EngineRuntime *runtime, EngineOperation operation,
                            const void *request, void *result);

/**
 * 获取默认运行时（已静态装配四个业务模块）
 *
 * @return 默认运行时指针
 */
EngineRuntime *engine_runtime_default(void);

/**
 * 初始化默认运行时
 *
 * @return 0 成功，-1 失败
 */
int engine_runtime_initialize_default(void);

/**
 * 关闭默认运行时
 */
void engine_runtime_shutdown_default(void);

/**
 * 通过默认运行时统一分发
 *
 * @param operation 操作标识
 * @param request 操作请求结构指针
 * @param result 操作结果结构指针
 * @return 0 已处理，非 0 调度失败
 */
int engine_runtime_dispatch_default(EngineOperation operation,
                                    const void *request, void *result);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_RUNTIME_ENGINE_RUNTIME_H */
