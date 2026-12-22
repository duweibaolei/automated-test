/**
 * @file engine_version.h
 * 引擎版本宏
 * <p>
 * CMake 通过 atp_engine_core 的 PUBLIC 定义注入 ATP_ENGINE_VERSION；
 * 非 CMake 构建时回退到此处唯一的默认值，避免多处 fallback 不一致。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_ENGINE_VERSION_H
#define ATP_ENGINE_ENGINE_VERSION_H

#ifdef __cplusplus
extern "C" {
#endif

#ifndef ATP_ENGINE_VERSION
#define ATP_ENGINE_VERSION "0.1.0"
#endif

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_ENGINE_VERSION_H */
