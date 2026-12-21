/**
 * @file engine_config.cpp
 * 引擎配置读取实现
 *
 * @Author ByDWL
 */

#include "types/engine_config.h"

#include <cstdlib>
#include <cstring>

#include "../common/engine_constants.h"

namespace {

constexpr int kDefaultPort = 9090;

/** 引擎端口环境变量名 */
constexpr const char* kEnvPort = "ENGINE_PORT";
/** TLS 开关环境变量名 */
constexpr const char* kEnvUseTls = "ENGINE_USE_TLS";

/**
 * 解析端口，非法值回落默认
 *
 * @param raw 原始字符串
 * @return 端口
 */
int parse_port(const char *raw) {
  if (raw == nullptr || raw[0] == '\0') {
    return kDefaultPort;
  }

  char *end = nullptr;
  const long value = std::strtol(raw, &end, 10);
  if (end == raw || *end != '\0' || value <= 0 || value > 65535) {
    return kDefaultPort;
  }
  return static_cast<int>(value);
}

} // namespace

/**
 * 从环境变量加载配置
 *
 * @return 引擎配置
 */
EngineConfig load_engine_config() {
  EngineConfig config{};
  config.port = parse_port(std::getenv(kEnvPort));

  const char *tls = std::getenv(kEnvUseTls);
  config.use_tls = tls != nullptr && std::strcmp(tls, ATP_BOOL_TRUE_STR) == 0;

  return config;
}
