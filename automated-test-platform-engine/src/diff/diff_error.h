/**
 * @file diff_error.h
 * Diff 模块错误结果构造（内部头文件）。
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_DIFF_ERROR_H
#define ATP_ENGINE_DIFF_ERROR_H

#include "types/diff_types.h"

// 未启用 libgit2 时本模块不参与编译，声明与实现保持同一保护范围
#if defined(ATP_HAVE_LIBGIT2)

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 构造错误结果
 *
 * @param code 错误码
 * @param message 静态或线程局部消息
 * @return Diff 结果
 */
DiffResult diff_make_error(int code, const char* message);

#ifdef __cplusplus
}
#endif

#endif /* ATP_HAVE_LIBGIT2 */

#endif /* ATP_ENGINE_DIFF_ERROR_H */
