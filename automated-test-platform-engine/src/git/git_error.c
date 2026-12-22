/**
 * @file git_error.c
 * libgit2 共享错误描述与仓库访问错误映射实现。
 *
 * @Author ByDWL
 */

#include "git_error.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <stdarg.h>
#include <string.h>

#include <git2.h>

#include "common/engine_constants.h"
#include "common/engine_messages.h"
#include "common/engine_status.h"
#include "common/error/engine_error.h"
#include "common/string/engine_string.h"

/**
 * 格式化错误消息到线程局部缓冲区
 *
 * @param format 格式串
 * @return 缓冲区指针
 */
const char* git_set_error(const char* format, ...) {
    va_list args;
    const char* message;

    va_start(args, format);
    message = engine_vset_error(format, args);
    va_end(args);
    return message;
}

/**
 * 读取 libgit2 最近一次错误描述
 *
 * @return 错误描述
 */
const char* git_last_error_detail(void) {
    const git_error* error = git_error_last();

    if (error == NULL || error->message == NULL) {
        return "未知的 libgit2 错误";
    }
    return error->message;
}

/**
 * 把克隆或仓库访问失败映射为通用结果码
 *
 * @param git_result libgit2 调用返回码
 * @param error_class libgit2 错误类别
 * @param detail 错误描述
 * @return 401 表示凭证失败，502 表示仓库不可达
 */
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

/**
 * 读取最近一次仓库访问错误并生成对外消息
 *
 * @param out_message 输出掩码后的错误消息
 * @return 映射后的错误码
 */
int git_last_repository_access_error(const char** out_message) {
    const char* detail = git_last_error_detail();
    const git_error* error = git_error_last();
    const int error_class = (error != NULL) ? error->klass : GIT_ERROR_NONE;
    const int code = git_error_map_clone(-1, error_class, detail);
    char masked_detail[ATP_URL_MASK_BUFFER_SIZE];
    // 错误文案可能带 user:token@ 形式的克隆地址，返回前统一掩码
    const char* safe_detail =
        atp_mask_url_credentials(detail, masked_detail, sizeof(masked_detail));
    const char* message = (code == ENGINE_UNAUTHORIZED)
                              ? engine_set_error(ATP_ENGINE_MSG_REPO_AUTH_FAILED_FORMAT,
                                                 safe_detail)
                              : engine_set_error(ATP_ENGINE_MSG_REPO_UNREACHABLE_FORMAT,
                                                 safe_detail);

    if (out_message != NULL) {
        *out_message = message;
    }
    return code;
}

#else
/** 未启用 libgit2 时占位，避免空翻译单元告警 */
typedef int git_error_not_built;
#endif /* ATP_HAVE_LIBGIT2 */
