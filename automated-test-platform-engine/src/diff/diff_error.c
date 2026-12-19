/**
 * @file diff_error.c
 * Diff 模块错误结果构造实现。
 *
 * @Author ByDWL
 */

#include "diff_error.h"

#include <stddef.h>

#if defined(ATP_HAVE_LIBGIT2)

/**
 * 构造错误结果
 *
 * @param code 错误码
 * @param message 静态或线程局部消息
 * @return Diff 结果
 */
DiffResult diff_make_error(int code, const char* message) {
    DiffResult result;

    result.code = code;
    result.message = message;
    result.file_diff_count = 0;
    result.file_diffs = NULL;
    result.patch_truncated = 0;

    return result;
}

#endif /* ATP_HAVE_LIBGIT2 */
