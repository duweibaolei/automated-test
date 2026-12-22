/**
 * @file engine_error.h
 * 引擎公共线程局部错误消息工具
 * <p>
 * 只负责错误消息格式化与线程局部存储，不包含 Git、Diff 或 Impact 业务语义；
 * 各模块通过包装函数复用同一缓冲区实现，避免重复维护多套格式化逻辑。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_COMMON_ERROR_ENGINE_ERROR_H
#define ATP_ENGINE_COMMON_ERROR_ENGINE_ERROR_H

#include <stdarg.h>

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 格式化错误消息到线程局部缓冲区
 *
 * @param format 格式串
 * @return 线程局部缓冲区指针
 */
const char* engine_set_error(const char* format, ...);

/**
 * 使用可变参数列表格式化错误消息
 *
 * @param format 格式串
 * @param args 可变参数列表
 * @return 线程局部缓冲区指针
 */
const char* engine_vset_error(const char* format, va_list args);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_COMMON_ERROR_ENGINE_ERROR_H */
