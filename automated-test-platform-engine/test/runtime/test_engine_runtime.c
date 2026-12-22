/**
 * @file test_engine_runtime.c
 * 引擎统一调度入口测试
 * <p>
 * 验证默认运行时装配的四个业务操作、统一分发、生命周期管理、
 * 自定义模块注册与重复注册拒绝。
 * </p>
 *
 * @Author ByDWL
 */

#include <stdio.h>
#include <string.h>

#include "runtime/engine_operations.h"
#include "runtime/engine_runtime.h"

/** 简单断言宏 */
#define ASSERT_EQ(a, b) do { \
    if ((a) != (b)) { \
        fprintf(stderr, "断言失败：%s == %s（第 %d 行）\n", #a, #b, __LINE__); \
        return 1; \
    } \
} while (0)

/** 初始化钩子调用次数 */
static int g_init_calls = 0;

/** 关闭钩子调用次数 */
static int g_shutdown_calls = 0;

/**
 * 自定义模块初始化钩子
 *
 * @return 0
 */
static int custom_module_initialize(void) {
    g_init_calls += 1;
    return 0;
}

/**
 * 自定义模块关闭钩子
 */
static void custom_module_shutdown(void) {
    g_shutdown_calls += 1;
}

/**
 * 自定义模块处理函数
 *
 * @param request 请求
 * @param result 结果
 * @return 0
 */
static int custom_module_handle(const void* request, void* result) {
    if (request == NULL || result == NULL) {
        return -1;
    }
    *(int*)result = *(const int*)request + 1;
    return 0;
}

/** 自定义模块操作绑定 */
static const EngineOperationBinding g_custom_operations[] = {
    {ENGINE_OP_HEALTH_CHECK, custom_module_handle},
};

/** 自定义模块描述 */
static const EngineModule g_custom_module = {
    "custom",
    custom_module_initialize,
    custom_module_shutdown,
    g_custom_operations,
    sizeof(g_custom_operations) / sizeof(g_custom_operations[0]),
};

/**
 * 验证默认运行时装配与统一分发
 *
 * @return 0 成功，1 失败
 */
static int test_default_runtime(void) {
    EngineRuntime* runtime = engine_runtime_default();
    EngineHealthRequest health_request;
    HealthResult health_result;
    EngineDiffRequest diff_request;
    DiffResult diff_result;

    ASSERT_EQ(runtime != NULL, 1);
    ASSERT_EQ(runtime->module_count, ENGINE_RUNTIME_DEFAULT_MODULE_COUNT);
    ASSERT_EQ(engine_runtime_has_operation(runtime, ENGINE_OP_DIFF_COMPUTE), 1);
    ASSERT_EQ(engine_runtime_has_operation(runtime, ENGINE_OP_IMPACT_ANALYZE), 1);
    ASSERT_EQ(engine_runtime_has_operation(runtime, ENGINE_OP_BRANCH_LIST), 1);
    ASSERT_EQ(engine_runtime_has_operation(runtime, ENGINE_OP_HEALTH_CHECK), 1);
    ASSERT_EQ(engine_runtime_initialize_default(), 0);
    ASSERT_EQ(runtime->initialized, 1);
    // 重复初始化应幂等
    ASSERT_EQ(engine_runtime_initialize_default(), 0);

    memset(&health_request, 0, sizeof(health_request));
    memset(&health_result, 0, sizeof(health_result));
    ASSERT_EQ(engine_runtime_dispatch_default(ENGINE_OP_HEALTH_CHECK,
                                              &health_request, &health_result), 0);
    ASSERT_EQ(health_result.healthy == 0 || health_result.healthy == 1, 1);
    ASSERT_EQ(health_result.version != NULL && health_result.version[0] != '\0', 1);

    // 通过统一入口触发 diff 参数校验，确保确实分派到业务模块
    memset(&diff_request, 0, sizeof(diff_request));
    memset(&diff_result, 0, sizeof(diff_result));
    ASSERT_EQ(engine_runtime_dispatch_default(ENGINE_OP_DIFF_COMPUTE,
                                              &diff_request, &diff_result), 0);
    ASSERT_EQ(diff_result.code == 400 || diff_result.code == 501, 1);
    ASSERT_EQ(diff_result.file_diffs == NULL, 1);

    ASSERT_EQ(engine_runtime_dispatch_default((EngineOperation)999, &health_request,
                                              &health_result), -1);
    ASSERT_EQ(engine_runtime_dispatch_default(ENGINE_OP_HEALTH_CHECK, NULL,
                                              &health_result), -1);
    ASSERT_EQ(engine_runtime_dispatch_default(ENGINE_OP_HEALTH_CHECK, &health_request,
                                              NULL), -1);

    engine_runtime_shutdown_default();
    ASSERT_EQ(runtime->initialized, 0);
    // 关闭后仍可重新初始化并继续分发
    ASSERT_EQ(engine_runtime_initialize_default(), 0);
    ASSERT_EQ(engine_runtime_dispatch_default(ENGINE_OP_HEALTH_CHECK,
                                              &health_request, &health_result), 0);
    ASSERT_EQ(health_result.healthy == 0 || health_result.healthy == 1, 1);
    engine_runtime_shutdown_default();
    return 0;
}

/**
 * 验证自定义注册、冲突拒绝与生命周期钩子
 *
 * @return 0 成功，1 失败
 */
static int test_custom_registration_and_lifecycle(void) {
    EngineRuntime runtime;
    EngineRuntime empty_runtime;
    EngineModule duplicate_name;
    EngineModule duplicate_operation;
    EngineModule duplicate_in_module;
    const EngineOperationBinding duplicate_binding[] = {
        {ENGINE_OP_HEALTH_CHECK, custom_module_handle},
    };
    const EngineOperationBinding self_duplicate_bindings[] = {
        {ENGINE_OP_HEALTH_CHECK, custom_module_handle},
        {ENGINE_OP_HEALTH_CHECK, custom_module_handle},
    };
    const int input = 41;
    int output = 0;

    engine_runtime_init(&runtime);
    engine_runtime_init(&empty_runtime);
    g_init_calls = 0;
    g_shutdown_calls = 0;

    duplicate_name = g_custom_module;
    duplicate_name.operations = g_custom_operations;
    duplicate_operation = g_custom_module;
    duplicate_operation.name = "duplicate_operation";
    duplicate_operation.operations = duplicate_binding;
    duplicate_in_module = g_custom_module;
    duplicate_in_module.name = "duplicate_in_module";
    duplicate_in_module.operations = self_duplicate_bindings;
    duplicate_in_module.operation_count = 2;

    // 空运行时也应拒绝模块内部重复绑定同一操作
    ASSERT_EQ(engine_runtime_register_module(&empty_runtime, &duplicate_in_module), -1);
    ASSERT_EQ(engine_runtime_register_module(&runtime, &g_custom_module), 0);
    ASSERT_EQ(engine_runtime_register_module(&runtime, &duplicate_name), -1);
    ASSERT_EQ(engine_runtime_register_module(&runtime, &duplicate_operation), -1);
    ASSERT_EQ(engine_runtime_register_module(&empty_runtime, NULL), -1);
    ASSERT_EQ(runtime.module_count, 1);

    ASSERT_EQ(engine_runtime_initialize(&runtime), 0);
    ASSERT_EQ(g_init_calls, 1);
    ASSERT_EQ(engine_runtime_initialize(&runtime), 0);
    ASSERT_EQ(g_init_calls, 1);
    // 初始化后禁止再注册模块
    ASSERT_EQ(engine_runtime_register_module(&runtime, &g_custom_module), -1);

    ASSERT_EQ(engine_runtime_dispatch(&runtime, ENGINE_OP_HEALTH_CHECK, &input, &output), 0);
    ASSERT_EQ(output, 42);

    engine_runtime_shutdown(&runtime);
    ASSERT_EQ(g_shutdown_calls, 1);
    engine_runtime_shutdown(&runtime);
    ASSERT_EQ(g_shutdown_calls, 1);
    ASSERT_EQ(runtime.initialized, 0);
    return 0;
}

/**
 * 测试入口
 *
 * @return 0 全部通过
 */
int main(void) {
    if (test_default_runtime() != 0) {
        return 1;
    }
    if (test_custom_registration_and_lifecycle() != 0) {
        return 1;
    }
    printf("test_engine_runtime：全部通过\n");
    return 0;
}
