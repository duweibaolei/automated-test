/**
 * @file engine_default_runtime.c
 * 默认引擎运行时组合根
 * <p>
 * 静态装配 diff、impact、branch、health 四个模块描述，是运行时层唯一知道
 * 全部业务模块的位置，业务模块之间互不引用。
 * </p>
 *
 * @Author ByDWL
 */

#include "runtime/engine_runtime.h"

/** 差异计算模块描述 */
extern const EngineModule diff_engine_module;

/** 影响分析模块描述 */
extern const EngineModule impact_analyzer_module;

/** 分支枚举模块描述 */
extern const EngineModule branch_lister_module;

/** 健康检查模块描述 */
extern const EngineModule health_check_module;

/** 默认运行时：模块表静态初始化，dispatch 只读访问，无需懒加载锁 */
static EngineRuntime g_default_runtime = {
    {&diff_engine_module, &impact_analyzer_module, &branch_lister_module,
     &health_check_module},
    ENGINE_RUNTIME_DEFAULT_MODULE_COUNT,
    0,
};

/**
 * 获取默认运行时
 *
 * @return 默认运行时指针
 */
EngineRuntime *engine_runtime_default(void) { return &g_default_runtime; }

/**
 * 初始化默认运行时
 *
 * @return 0 成功，-1 失败
 */
int engine_runtime_initialize_default(void) {
  return engine_runtime_initialize(&g_default_runtime);
}

/**
 * 关闭默认运行时
 */
void engine_runtime_shutdown_default(void) {
  engine_runtime_shutdown(&g_default_runtime);
}

/**
 * 通过默认运行时统一分发
 *
 * @param operation 操作标识
 * @param request 请求结构指针
 * @param result 结果结构指针
 * @return 0 已处理，非 0 调度失败
 */
int engine_runtime_dispatch_default(EngineOperation operation,
                                    const void *request, void *result) {
  return engine_runtime_dispatch(&g_default_runtime, operation, request, result);
}
