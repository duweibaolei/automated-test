/**
 * @file engine_config.cpp
 * 引擎配置读取实现
 *
 * @Author ByDWL
 */

#include "types/engine_config.h"

#include <cstdlib>
#include <cstring>
#include <string>

#include "../common/engine_constants.h"

namespace {

constexpr int kDefaultPort = 9090;

/** 引擎端口环境变量名 */
constexpr const char* kEnvPort = "ENGINE_PORT";
/** TLS 开关环境变量名 */
constexpr const char* kEnvUseTls = "ENGINE_USE_TLS";

/**
 * 读取环境变量字符串，未设置时返回空串
 *
 * @param name 变量名
 * @return 环境变量值
 */
std::string read_env_string(const char *name) {
#if defined(_MSC_VER)
  char *raw = nullptr;
  size_t length = 0;
  std::string value;

  if (_dupenv_s(&raw, &length, name) == 0 && raw != nullptr) {
    value = raw;
    std::free(raw);
  }
  return value;
#else
  const char *raw = std::getenv(name);
  return raw != nullptr ? raw : "";
#endif
}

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
  const std::string port = read_env_string(kEnvPort);
  const std::string tls = read_env_string(kEnvUseTls);

  config.port = parse_port(port.c_str());
  config.use_tls = !tls.empty() && tls == ATP_BOOL_TRUE_STR;

  return config;
}
