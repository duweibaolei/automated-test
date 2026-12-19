/**
 * @file impact_error.c
 * 影响分析错误构造实现
 *
 * @Author ByDWL
 */

#include "impact_error.h"

#include "common/engine_platform.h"

#include <stdarg.h>
#include <stdio.h>

#if defined(ATP_HAVE_LIBGIT2)
#include <git2.h>
#endif

/** 错误消息缓冲区大小 */
#define IMPACT_ERROR_BUFFER_SIZE 512

/** 线程局部错误缓冲区 */
static ATP_THREAD_LOCAL char g_impact_error_buffer[IMPACT_ERROR_BUFFER_SIZE];

/**
 * 格式化错误消息到线程局部缓冲区
 *
 * @param format 格式串
 * @return 缓冲区指针
 */
const char* impact_set_error(const char* format, ...) {
    va_list args;

    va_start(args, format);
    (void)vsnprintf(g_impact_error_buffer, sizeof(g_impact_error_buffer), format, args);
    va_end(args);
    g_impact_error_buffer[sizeof(g_impact_error_buffer) - 1] = '\0';

    return g_impact_error_buffer;
}

/**
 * 读取 libgit2 最近一次错误描述
 *
 * @return 错误描述
 */
const char* impact_last_git_error(void) {
#if defined(ATP_HAVE_LIBGIT2)
    const git_error* error = git_error_last();

    if (error != NULL && error->message != NULL) {
        return error->message;
    }
#endif
    return "未知的仓库错误";
}

/**
 * 构造错误结果
 *
 * @param code 错误码
 * @param message 消息
 * @return 影响分析结果
 */
ImpactResult impact_make_error(int code, const char* message) {
    ImpactResult result;

    result.code = code;
    result.message = message;
    result.impact_count = 0;
    result.impacts = NULL;

    return result;
}
