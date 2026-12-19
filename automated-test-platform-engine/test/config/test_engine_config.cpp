/**
 * @file test_engine_config.cpp
 * 引擎配置读取测试
 *
 * @Author ByDWL
 */

#include <cstdlib>
#include <iostream>

#include "types/engine_config.h"

namespace {

/** 简单断言宏 */
#define ASSERT_EQ(actual, expected) do { \
    if ((actual) != (expected)) { \
        std::cerr << "断言失败：" << #actual << " == " << #expected \
                  << "（第 " << __LINE__ << " 行）" << std::endl; \
        return 1; \
    } \
} while (0)

/**
 * 设置环境变量
 *
 * @param key 键
 * @param value 值
 */
void set_env(const char* key, const char* value) {
#ifdef _WIN32
    _putenv_s(key, value);
#else
    setenv(key, value, 1);
#endif
}

/**
 * 清空环境变量
 *
 * @param key 键
 */
void clear_env(const char* key) {
#ifdef _WIN32
    _putenv_s(key, "");
#else
    unsetenv(key);
#endif
}

}  // 匿名命名空间

/**
 * 测试入口
 *
 * @return 0 全部通过
 */
int main() {
    /* ==================== 测试1: 默认配置 ==================== */
    clear_env("ENGINE_PORT");
    clear_env("ENGINE_USE_TLS");

    EngineConfig defaults = load_engine_config();
    ASSERT_EQ(defaults.port, 9090);
    ASSERT_EQ(defaults.use_tls, false);

    /* ==================== 测试2: 环境变量覆盖 ==================== */
    set_env("ENGINE_PORT", "12345");
    set_env("ENGINE_USE_TLS", "true");

    EngineConfig overridden = load_engine_config();
    ASSERT_EQ(overridden.port, 12345);
    ASSERT_EQ(overridden.use_tls, true);

    /* ==================== 测试3: 非法端口回落默认 ==================== */
    set_env("ENGINE_PORT", "abc");

    EngineConfig invalid = load_engine_config();
    ASSERT_EQ(invalid.port, 9090);

    std::cout << "test_engine_config：全部通过" << std::endl;
    return 0;
}
