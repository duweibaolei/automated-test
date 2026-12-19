/**
 * @file git_error.c
 * libgit2 共享错误描述与仓库访问错误映射实现。
 *
 * @Author ByDWL
 */

#include "git_error.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <stdarg.h>
#include <stdio.h>
#include <string.h>

#include <git2.h>

#include "common/engine_platform.h"
#include "common/engine_status.h"

/** 错误消息缓冲区大小 */
#define GIT_ERROR_BUFFER_SIZE 512

/** 线程局部错误消息缓冲区 */
static ATP_THREAD_LOCAL char g_git_error_buffer[GIT_ERROR_BUFFER_SIZE];

const char* git_set_error(const char* format, ...) {
    va_list args;

    va_start(args, format);
    vsnprintf(g_git_error_buffer, sizeof(g_git_error_buffer), format, args);
    va_end(args);
    g_git_error_buffer[sizeof(g_git_error_buffer) - 1] = '\0';

    return g_git_error_buffer;
}

const char* git_last_error_detail(void) {
    const git_error* error = git_error_last();

    if (error == NULL || error->message == NULL) {
        return "未知的 libgit2 错误";
    }
    return error->message;
}

int git_error_map_clone(int git_result, int error_class, const char* detail) {
    // 主口径：返回码与错误类别
    if (git_result == GIT_EAUTH || error_class == GIT_ERROR_SSH) {
        return ENGINE_UNAUTHORIZED;
    }
    if (error_class == GIT_ERROR_NET || error_class == GIT_ERROR_HTTP) {
        return ENGINE_BAD_GATEWAY;
    }

    // 兜底：类别不可用时回退到错误文案，属已知脆弱路径
    // 只匹配凭证语义片段，避免 author/oauth 等普通路径片段被误判为凭证失败
    if (detail != NULL &&
        (strstr(detail, "401") != NULL ||
         strstr(detail, "403") != NULL ||
         strstr(detail, "authentication") != NULL ||
         strstr(detail, "Authentication") != NULL ||
         strstr(detail, "invalid credentials") != NULL ||
         strstr(detail, "could not read Username") != NULL)) {
        return ENGINE_UNAUTHORIZED;
    }

    return ENGINE_BAD_GATEWAY;
}

#endif /* ATP_HAVE_LIBGIT2 */
