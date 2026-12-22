/**
 * @file engine_platform.h
 * 引擎平台相关宏定义。
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_PLATFORM_H
#define ATP_ENGINE_PLATFORM_H

#ifdef __cplusplus
extern "C" {
#endif

#if defined(_MSC_VER)
#define ATP_THREAD_LOCAL __declspec(thread)
#else
#define ATP_THREAD_LOCAL _Thread_local
#endif

/** POSIX 临时目录环境变量名 */
#define ATP_ENGINE_ENV_TMPDIR "TMPDIR"
/** POSIX 默认临时目录 */
#define ATP_ENGINE_DEFAULT_TEMP_DIR "/tmp"

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_PLATFORM_H */
