/**
 * @file diff_session.c
 * Diff 仓库访问与提交区间解析会话实现
 *
 * @Author ByDWL
 */

#include "diff/engine/diff_session.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <stdio.h>
#include <string.h>

#include "common/engine_constants.h"
#include "common/engine_messages.h"
#include "common/engine_status.h"
#include "common/fs/engine_temp_dir.h"
#include "git/git_error.h"
#include "git/cache/repo_cache.h"

/**
 * 初始化空会话
 *
 * @param session 会话
 */
static void diff_session_init(DiffSession* session) {
    memset(session, 0, sizeof(*session));
}

/**
 * 把 libgit2 错误包装为 diff 错误码与消息
 *
 * @param session 会话
 * @param code 错误码
 * @param format 消息格式
 * @param out_code 输出错误码
 * @param out_message 输出错误消息
 * @return 固定返回 -1
 */
static int diff_session_fail(DiffSession* session, int code, const char* format,
                             int* out_code, const char** out_message) {
    *out_code = code;
    *out_message = git_set_error(format, git_last_error_detail());
    diff_session_release(session);
    return -1;
}

/**
 * 打开仓库缓存并接管独占临时目录
 *
 * @param session 会话
 * @param repo_id 仓库 ID
 * @param repo_url 仓库 URL
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param out_code 输出错误码
 * @param out_message 输出错误消息
 * @return 0 成功，-1 失败
 */
static int diff_session_open_repository(DiffSession* session,
                                        long long repo_id,
                                        const char* repo_url,
                                        const char* credential_type,
                                        const char* credential_key,
                                        int* out_code,
                                        const char** out_message) {
    RepoCacheResult repo_session;

    memset(&repo_session, 0, sizeof(repo_session));
    if (git_libgit2_init() < 0) {
        return diff_session_fail(session, ENGINE_INTERNAL_ERROR,
                                 "libgit2 初始化失败：%s", out_code, out_message);
    }
    session->libgit2_ready = 1;
    if (repo_cache_open(repo_url, credential_type, credential_key, repo_id,
                        &repo_session) != 0) {
        *out_code = git_last_repository_access_error(out_message);
        diff_session_release(session);
        return -1;
    }
    session->repository = repo_session.repository;
    memcpy(session->temp_path, repo_session.path, sizeof(session->temp_path));
    session->has_temp_path = repo_session.cached ? 0 : 1;
    return 0;
}

/**
 * 解析单个提交并剥离为树对象
 *
 * @param session 会话
 * @param revision 修订表达式
 * @param label 修订用途说明
 * @param out_object 输出提交对象
 * @param out_tree 输出树对象
 * @param out_code 输出错误码
 * @param out_message 输出错误消息
 * @return 0 成功，-1 失败
 */
static int diff_session_resolve_tree(DiffSession* session, const char* revision,
                                     const char* label, git_object** out_object,
                                     git_tree** out_tree, int* out_code,
                                     const char** out_message) {
    git_object* tree_object = NULL;
    int rc;

    rc = git_revparse_single(out_object, session->repository, revision);
    if (rc != 0) {
        *out_code = ENGINE_NOT_FOUND;
        *out_message = git_set_error("%s提交 '%s' 不存在：%s", label, revision,
                                     git_last_error_detail());
        return -1;
    }
    rc = git_object_peel(&tree_object, *out_object, GIT_OBJECT_TREE);
    if (rc != 0) {
        *out_code = ENGINE_UNPROCESSABLE_ENTITY;
        *out_message = git_set_error("%s提交不是树对象：%s", label,
                                     git_last_error_detail());
        return -1;
    }
    *out_tree = (git_tree*)tree_object;
    return 0;
}

/**
 * 解析起止提交与树对象
 *
 * @param session 会话
 * @param start_commit 起始提交
 * @param end_revision 结束修订
 * @param out_code 输出错误码
 * @param out_message 输出错误消息
 * @return 0 成功，-1 失败
 */
static int diff_session_resolve_commits(DiffSession* session,
                                        const char* start_commit,
                                        const char* end_revision,
                                        int* out_code,
                                        const char** out_message) {
    if (diff_session_resolve_tree(session, start_commit, "起始",
                                  &session->start_object, &session->start_tree,
                                  out_code, out_message) != 0) {
        return -1;
    }
    if (diff_session_resolve_tree(session, end_revision, "结束",
                                  &session->end_object, &session->end_tree,
                                  out_code, out_message) != 0) {
        return -1;
    }
    return 0;
}

/**
 * 计算树到树的差异并开启重命名识别
 *
 * @param session 会话
 * @param out_code 输出错误码
 * @param out_message 输出错误消息
 * @return 0 成功，-1 失败
 */
static int diff_session_build_diff(DiffSession* session, int* out_code,
                                   const char** out_message) {
    git_diff_options diff_options = GIT_DIFF_OPTIONS_INIT;
    git_diff_find_options find_options = GIT_DIFF_FIND_OPTIONS_INIT;
    int rc;

    diff_options.flags = GIT_DIFF_INCLUDE_TYPECHANGE;
    rc = git_diff_tree_to_tree(&session->diff, session->repository,
                               session->start_tree, session->end_tree, &diff_options);
    if (rc != 0) {
        *out_code = ENGINE_INTERNAL_ERROR;
        *out_message = git_set_error("差异计算失败：%s", git_last_error_detail());
        return -1;
    }
    find_options.flags = GIT_DIFF_FIND_RENAMES;
    // 重命名识别失败不阻断统计
    (void)git_diff_find_similar(session->diff, &find_options);
    return 0;
}

/**
 * 打开仓库并构建代码差异会话
 *
 * @param session 会话输出
 * @param repo_id 仓库 ID
 * @param repo_url 仓库 URL
 * @param branch 分支名称
 * @param start_commit 起始提交
 * @param end_commit 结束提交
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param cancel_token 取消令牌
 * @param out_code 输出错误码
 * @param out_message 输出错误消息
 * @return 0 成功，-1 失败
 */
int diff_session_open(DiffSession* session,
                      long long repo_id,
                      const char* repo_url,
                      const char* branch,
                      const char* start_commit,
                      const char* end_commit,
                      const char* credential_type,
                      const char* credential_key,
                      const AtpCancelToken* cancel_token,
                      int* out_code,
                      const char** out_message) {
    const char* end_revision;

    diff_session_init(session);
    end_revision = (end_commit != NULL && end_commit[0] != '\0')
                       ? end_commit
                       : ((branch != NULL && branch[0] != '\0') ? branch : ATP_GIT_REF_HEAD);
    if (diff_session_open_repository(session, repo_id, repo_url, credential_type,
                                     credential_key, out_code, out_message) != 0) {
        return -1;
    }
    // 克隆可能耗时较长，完成后立即检查取消与截止时间
    if (atp_cancel_requested(cancel_token) != 0) {
        *out_code = ENGINE_REQUEST_CANCELLED;
        *out_message = ATP_ENGINE_MSG_REQUEST_CANCELLED;
        diff_session_release(session);
        return -1;
    }
    if (diff_session_resolve_commits(session, start_commit, end_revision,
                                     out_code, out_message) != 0 ||
        diff_session_build_diff(session, out_code, out_message) != 0) {
        diff_session_release(session);
        return -1;
    }
    return 0;
}

/**
 * 释放会话持有的全部资源
 *
 * @param session 会话
 */
void diff_session_release(DiffSession* session) {
    if (session == NULL) {
        return;
    }
    git_diff_free(session->diff);
    git_tree_free(session->start_tree);
    git_tree_free(session->end_tree);
    git_object_free(session->start_object);
    git_object_free(session->end_object);
    git_repository_free(session->repository);
    session->diff = NULL;
    session->start_tree = NULL;
    session->end_tree = NULL;
    session->start_object = NULL;
    session->end_object = NULL;
    session->repository = NULL;

    if (session->has_temp_path) {
        // 删除结果需要可见：失败时残留目录会随调用次数累积
        if (engine_temp_dir_remove(session->temp_path) != 0) {
            fprintf(stderr, "[atp-engine] diff 临时目录清理失败，需人工处理\n");
        }
        session->has_temp_path = 0;
    }
    if (session->libgit2_ready) {
        git_libgit2_shutdown();
        session->libgit2_ready = 0;
    }
}

#else
/** 未启用 libgit2 时占位，避免空翻译单元告警 */
typedef int diff_session_not_built;
#endif /* ATP_HAVE_LIBGIT2 */
