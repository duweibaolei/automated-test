/**
 * @file engine_runtime.c
 * 引擎通用模块注册与调度实现
 * <p>
 * 不感知具体业务模块，只维护模块描述表、生命周期钩子调用与按操作分发。
 * </p>
 *
 * @Author ByDWL
 */

#include "runtime/engine_runtime.h"

#include <string.h>

/**
 * 初始化空运行时
 *
 * @param runtime 运行时
 */
void engine_runtime_init(EngineRuntime *runtime) {
  if (runtime == NULL) {
    return;
  }
  memset(runtime, 0, sizeof(*runtime));
}

/**
 * 判断模块是否与已注册模块重复
 *
 * @param runtime 运行时
 * @param module 待注册模块
 * @return 重复返回 1
 */
static int engine_runtime_is_duplicate(const EngineRuntime *runtime,
                                       const EngineModule *module) {
  size_t module_index;

  for (module_index = 0; module_index < runtime->module_count; ++module_index) {
    const EngineModule *existing = runtime->modules[module_index];
    size_t operation_index;

    if (strcmp(existing->name, module->name) == 0) {
      return 1;
    }
    for (operation_index = 0; operation_index < module->operation_count;
         ++operation_index) {
      if (engine_runtime_has_operation(runtime,
                                       module->operations[operation_index].operation) != 0) {
        return 1;
      }
    }
  }
  return 0;
}

/**
 * 校验模块描述合法性
 *
 * @param module 模块描述
 * @return 合法返回 1
 */
static int engine_runtime_module_valid(const EngineModule *module) {
  size_t index;

  if (module == NULL || module->name == NULL || module->name[0] == '\0' ||
      module->operations == NULL || module->operation_count == 0U) {
    return 0;
  }
  for (index = 0; index < module->operation_count; ++index) {
    size_t previous;
    if (module->operations[index].handler == NULL) {
      return 0;
    }
    for (previous = 0; previous < index; ++previous) {
      if (module->operations[previous].operation == module->operations[index].operation) {
        return 0;
      }
    }
  }
  return 1;
}

/**
 * 注册业务模块
 *
 * @param runtime 运行时
 * @param module 模块描述
 * @return 0 成功，-1 失败
 */
int engine_runtime_register_module(EngineRuntime *runtime, const EngineModule *module) {
  if (runtime == NULL || runtime->initialized != 0 ||
      engine_runtime_module_valid(module) == 0 ||
      runtime->module_count >= ENGINE_RUNTIME_MAX_MODULES ||
      engine_runtime_is_duplicate(runtime, module) != 0) {
    return -1;
  }
  runtime->modules[runtime->module_count] = module;
  runtime->module_count += 1U;
  return 0;
}

/**
 * 回滚已初始化模块
 *
 * @param runtime 运行时
 * @param initialized 已初始化标记数组
 * @param count 需要回滚的模块数量
 */
static void engine_runtime_rollback(EngineRuntime *runtime,
                                    const int *initialized,
                                    size_t count) {
  while (count > 0U) {
    --count;
    if (initialized[count] != 0 && runtime->modules[count]->shutdown != NULL) {
      runtime->modules[count]->shutdown();
    }
  }
}

/**
 * 执行全部模块的初始化钩子
 *
 * @param runtime 运行时
 * @return 0 成功，-1 失败
 */
int engine_runtime_initialize(EngineRuntime *runtime) {
  int initialized[ENGINE_RUNTIME_MAX_MODULES] = {0};
  size_t index;

  if (runtime == NULL) {
    return -1;
  }
  if (runtime->initialized != 0) {
    return 0;
  }
  for (index = 0; index < runtime->module_count; ++index) {
    const EngineModule *module = runtime->modules[index];
    if (module->initialize != NULL && module->initialize() != 0) {
      engine_runtime_rollback(runtime, initialized, index);
      return -1;
    }
    initialized[index] = 1;
  }
  runtime->initialized = 1;
  return 0;
}

/**
 * 按注册逆序执行关闭钩子并复位初始化状态
 *
 * @param runtime 运行时
 */
void engine_runtime_shutdown(EngineRuntime *runtime) {
  size_t index;

  if (runtime == NULL || runtime->initialized == 0) {
    return;
  }
  for (index = runtime->module_count; index > 0U; --index) {
    const EngineModule *module = runtime->modules[index - 1U];
    if (module->shutdown != NULL) {
      module->shutdown();
    }
  }
  runtime->initialized = 0;
}

/**
 * 在模块表中查找操作处理函数
 *
 * @param runtime 运行时
 * @param operation 操作标识
 * @return 处理函数指针，未注册返回 NULL
 */
static EngineOperationHandler engine_runtime_find_handler(const EngineRuntime *runtime,
                                                          EngineOperation operation) {
  size_t module_index;

  if (runtime == NULL) {
    return NULL;
  }
  for (module_index = 0; module_index < runtime->module_count; ++module_index) {
    const EngineModule *module = runtime->modules[module_index];
    size_t operation_index;

    for (operation_index = 0; operation_index < module->operation_count;
         ++operation_index) {
      const EngineOperationBinding *binding = &module->operations[operation_index];
      if (binding->operation == operation) {
        return binding->handler;
      }
    }
  }
  return NULL;
}

/**
 * 判断运行时是否注册了指定操作
 *
 * @param runtime 运行时
 * @param operation 操作标识
 * @return 已注册返回 1，否则返回 0
 */
int engine_runtime_has_operation(const EngineRuntime *runtime, EngineOperation operation) {
  return engine_runtime_find_handler(runtime, operation) != NULL ? 1 : 0;
}

/**
 * 按操作标识统一分发请求
 *
 * @param runtime 运行时
 * @param operation 操作标识
 * @param request 请求结构指针
 * @param result 结果结构指针
 * @return 0 已处理，-1 失败
 */
int engine_runtime_dispatch(EngineRuntime *runtime, EngineOperation operation,
                            const void *request, void *result) {
  EngineOperationHandler handler;

  if (request == NULL || result == NULL) {
    return -1;
  }
  handler = engine_runtime_find_handler(runtime, operation);
  if (handler == NULL) {
    return -1;
  }
  return handler(request, result) == 0 ? 0 : -1;
}
