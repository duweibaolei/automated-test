/**
 * @file diff_engine.c
 * Diff 计算模块入口（基于 libgit2 内置 xdiff）
 * <p>
 * 只负责参数校验、取消前置检查与编排会话和收集执行器；
 * 仓库/提交会话由 diff/engine/diff_session 负责，遍历与补丁预算由
 * diff/engine/diff_collect_runner 负责，临时目录复用 common/fs。
 * </p>
 * <p>
 * 内存约定遵循 diff_types.h：file_path、change_type、changed_lines、file_diffs
 * 由收集器分配，调用方通过 diff_result_free 释放（唯一释放实现）；
 * message 指向静态字符串或线程局部缓冲区，禁止释放。
 * </p>
 *
 * @Author ByDWL
 */

#include "diff_engine.h"

#include <stddef.h>

#include "common/engine_messages.h"
#include "common/engine_status.h"

#if defined(ATP_HAVE_LIBGIT2)

#include "diff/error/diff_error.h"
#include "diff/engine/diff_collect_runner.h"
#include "diff/engine/diff_session.h"

/** 无差异消息（静态字符串） */
static const char ATP_DIFF_EMPTY_MESSAGE[] = "给定提交之间没有差异";

/**
 * 执行代码差异计算，支持取消
 *
 * @param repo_id 仓库ID
 * @param repo_url 仓库URL
 * @param branch 分支名称
 * @param start_commit 起始提交
 * @param end_commit 结束提交
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param cancel_token 取消令牌，可为 NULL
 * @return Diff 计算结果
 */
DiffResult diff_engine_compute_cancelable(
    long long repo_id,
    const char* repo_url,
    const char* branch,
    const char* start_commit,
    const char* end_commit,
    const char* credential_type,
    const char* credential_key,
    const AtpCancelToken* cancel_token
) {
    DiffSession session;
    DiffResult result;
    int error_code = ENGINE_INTERNAL_ERROR;
    const char* error_message = NULL;
    int delta_count;

    if (repo_url == NULL || repo_url[0] == '\0') {
        return diff_make_error(ENGINE_BAD_REQUEST, ATP_ENGINE_MSG_REPO_URL_REQUIRED);
    }
    if (start_commit == NULL || start_commit[0] == '\0') {
        return diff_make_error(ENGINE_BAD_REQUEST, "起始提交不能为空");
    }
    if (atp_cancel_requested(cancel_token) != 0) {
        return diff_make_error(ENGINE_REQUEST_CANCELLED, ATP_ENGINE_MSG_REQUEST_CANCELLED);
    }
    if (diff_session_open(&session, repo_id, repo_url, branch, start_commit,
                          end_commit, credential_type, credential_key,
                          cancel_token, &error_code, &error_message) != 0) {
        return diff_make_error(error_code, error_message);
    }

    delta_count = (int)git_diff_num_deltas(session.diff);
    if (delta_count == 0) {
        result.code = ENGINE_OK;
        result.message = ATP_DIFF_EMPTY_MESSAGE;
        result.file_diff_count = 0;
        result.file_diffs = NULL;
        result.patch_truncated = 0;
    } else {
        result = diff_collect_runner_execute(session.diff, delta_count, cancel_token);
    }
    diff_session_release(&session);
    return result;
}

#else /* ATP_HAVE_LIBGIT2 */

/**
 * 执行代码差异计算（未编译 libgit2 支持）
 *
 * @param repo_id 仓库ID
 * @param repo_url 仓库URL
 * @param branch 分支名称
 * @param start_commit 起始提交
 * @param end_commit 结束提交
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param cancel_token 取消令牌
 * @return 错误结果
 */
DiffResult diff_engine_compute_cancelable(
    long long repo_id,
    const char* repo_url,
    const char* branch,
    const char* start_commit,
    const char* end_commit,
    const char* credential_type,
    const char* credential_key,
    const AtpCancelToken* cancel_token
) {
    DiffResult result;

    result.code = ENGINE_NOT_IMPLEMENTED;
    result.message = ATP_ENGINE_MSG_LIBGIT2_NOT_COMPILED;
    result.file_diff_count = 0;
    result.file_diffs = NULL;
    result.patch_truncated = 0;

    // 抑制未使用参数警告
    (void)repo_id;
    (void)repo_url;
    (void)branch;
    (void)start_commit;
    (void)end_commit;
    (void)credential_type;
    (void)credential_key;
    (void)cancel_token;

    return result;
}

#endif /* ATP_HAVE_LIBGIT2 */

/**
 * 执行代码差异计算
 * <p>
 * 无取消令牌的兼容入口，两个编译分支共用；取消语义统一由
 * diff_engine_compute_cancelable 承担。
 * </p>
 *
 * @param repo_id 仓库ID
 * @param repo_url 仓库URL
 * @param branch 分支名称
 * @param start_commit 起始提交
 * @param end_commit 结束提交
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @return Diff 计算结果
 */
DiffResult diff_engine_compute(
    long long repo_id,
    const char* repo_url,
    const char* branch,
    const char* start_commit,
    const char* end_commit,
    const char* credential_type,
    const char* credential_key
) {
    return diff_engine_compute_cancelable(repo_id, repo_url, branch, start_commit,
                                          end_commit, credential_type, credential_key,
                                          NULL);
}
