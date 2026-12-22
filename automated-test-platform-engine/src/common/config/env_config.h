/**
 * @file env_config.h
 * C++ 侧环境变量整数配置读取工具
 * <p>
 * 只负责读取并校验正整数配置，不包含任何业务默认值；默认值由调用方提供。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_COMMON_CONFIG_ENV_CONFIG_H
#define ATP_ENGINE_COMMON_CONFIG_ENV_CONFIG_H

#include <cstdlib>

/** C++ 公共配置读取工具 */
namespace atp_config {

/**
 * 读取环境变量中的正整数配置
 *
 * @param name 变量名
 * @param fallback 默认值
 * @return 配置值，未设置或非正数时返回默认值
 */
inline long long read_env_integer(const char* name, long long fallback) {
    long long parsed = 0;
    int has_value = 0;

    if (name == nullptr) {
        return fallback;
    }
#if defined(_MSC_VER)
    char* raw = nullptr;
    size_t length = 0;

    if (_dupenv_s(&raw, &length, name) == 0 && raw != nullptr) {
        if (raw[0] != '\0') {
            parsed = std::atoll(raw);
            has_value = parsed > 0;
        }
        std::free(raw);
    }
#else
    const char* raw = std::getenv(name);

    if (raw != nullptr && raw[0] != '\0') {
        parsed = std::atoll(raw);
        has_value = parsed > 0;
    }
#endif
    return has_value ? parsed : fallback;
}

} // namespace atp_config

#endif /* ATP_ENGINE_COMMON_CONFIG_ENV_CONFIG_H */
