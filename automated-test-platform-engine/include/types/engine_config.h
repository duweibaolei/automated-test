/**
 * @file engine_config.h
 * 引擎配置读取接口
 * <p>
 * 只从环境变量读取端口与 TLS 开关，不依赖任何引擎内部模块。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_TYPES_ENGINE_CONFIG_H
#define ATP_ENGINE_TYPES_ENGINE_CONFIG_H

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 引擎运行配置
 */
struct EngineConfig {
  int port;     /**< 监听端口 */
  bool use_tls; /**< 是否启用 TLS */
};

/**
 * 从环境变量加载配置
 * <p>
 * ENGINE_PORT 默认 9090，非法值回落默认；ENGINE_USE_TLS 仅 "true" 为真。
 * </p>
 *
 * @return 引擎配置
 */
EngineConfig load_engine_config();

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_TYPES_ENGINE_CONFIG_H */
