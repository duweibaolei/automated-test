/**
 * @file diff_session.h
 * Diff 仓库访问与提交区间解析会话
 * <p>
 * 只负责打开仓库缓存、解析提交与树对象并生成 libgit2 diff 句柄，
 * 不执行遍历回调与结果裁剪。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_DIFF_ENGINE_DIFF_SESSION_H
#define ATP_ENGINE_DIFF_ENGINE_DIFF_SESSION_H

#if defined(ATP_HAVE_LIBGIT2)

#include <git2.h>

#include "common/fs/engine_temp_dir.h"
#include "types/cancel_types.h"
#include "types/diff_types.h"

#ifdef __cplusplus
extern "C" {
#endif

/** Diff 会话 */
typedef struct DiffSession {
    git_repository* repository;             /**< 仓库句柄 */
    git_object* start_object;               /**< 起始提交对象 */
    git_object* end_object;                 /**< 结束提交对象 */
    git_tree* start_tree;                   /**< 起始树 */
    git_tree* end_tree;                     /**< 结束树 */
    git_diff* diff;                         /**< 差异对象 */
    char temp_path[ENGINE_TEMP_PATH_SIZE];  /**< 临时目录 */
    int has_temp_path;                      /**< 是否持有独占临时目录 */
    int libgit2_ready;                      /**< 是否已初始化 libgit2 */
} DiffSession;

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
 * @param out_code 失败时输出错误码
 * @param out_message 失败时输出错误消息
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
                      const char** out_message);

/**
 * 释放会话持有的全部资源
 *
 * @param session 会话
 */
void diff_session_release(DiffSession* session);

#ifdef __cplusplus
}
#endif

#endif /* ATP_HAVE_LIBGIT2 */

#endif /* ATP_ENGINE_DIFF_ENGINE_DIFF_SESSION_H */
