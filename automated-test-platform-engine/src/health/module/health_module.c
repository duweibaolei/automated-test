/**
 * @file health_module.c
 * 健康检查模块的统一调度描述
 *
 * @Author ByDWL
 */

#include "health.h"

#include "runtime/engine_operations.h"

/**
 * 处理健康检查操作
 *
 * @param request EngineHealthRequest 指针
 * @param result HealthResult 指针
 * @return 0 成功，-1 参数非法
 */
static int health_module_handle(const void *request, void *result) {
  HealthResult *health_result = (HealthResult *)result;

  if (request == NULL || health_result == NULL) {
    return -1;
  }
  *health_result = engine_health_check();
  return 0;
}

/** 健康检查模块操作绑定 */
static const EngineOperationBinding g_health_operations[] = {
    {ENGINE_OP_HEALTH_CHECK, health_module_handle},
};

/** 健康检查模块描述 */
const EngineModule health_check_module = {
    "health",
    NULL,
    NULL,
    g_health_operations,
    sizeof(g_health_operations) / sizeof(g_health_operations[0]),
};
