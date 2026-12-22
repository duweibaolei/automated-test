/**
 * @file impact_analyzer_stub.c
 * 影响分析未编译 libgit2 时的降级实现
 * <p>
 * 未启用 libgit2 时保持与分析实现一致的入口符号，返回 501 错误码与统一中文提示。
 * </p>
 *
 * @Author ByDWL
 */

#include "../impact_internal.h"
#include "common/engine_messages.h"
#include "common/engine_status.h"
#include "impact_error.h"
#include "types/cancel_types.h"

#if !defined(ATP_HAVE_LIBGIT2)

/**
 * 执行影响范围分析（未编译 libgit2 支持）
 *
 * @param repo_id 仓库ID
 * @param repo_url 仓库URL
 * @param branch 分支名称
 * @param end_commit 结束提交
 * @param changed_files 变更文件列表（含行号）
 * @param changed_file_count 变更文件数量
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @return 错误结果
 */
ImpactResult impact_analyzer_analyze_cancelable(
    long long repo_id,
    const char* repo_url,
    const char* branch,
    const char* end_commit,
    const ImpactChangedFile* changed_files,
    int changed_file_count,
    const char* credential_type,
    const char* credential_key,
    const AtpCancelToken* cancel_token
) {
    // 抑制未使用参数警告
    (void)repo_id;
    (void)repo_url;
    (void)branch;
    (void)end_commit;
    (void)changed_files;
    (void)changed_file_count;
    (void)credential_type;
    (void)credential_key;
    (void)cancel_token;

    return impact_make_error(ENGINE_NOT_IMPLEMENTED,
                             ATP_ENGINE_MSG_LIBGIT2_NOT_COMPILED);
}

/**
 * 执行影响范围分析（未启用 libgit2 时的降级实现）
 *
 * @param repo_id 仓库ID
 * @param repo_url 仓库URL
 * @param branch 分支名称
 * @param end_commit 结束提交
 * @param changed_files 变更文件列表
 * @param changed_file_count 变更文件数量
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @return 错误结果
 */
ImpactResult impact_analyzer_analyze(
    long long repo_id,
    const char* repo_url,
    const char* branch,
    const char* end_commit,
    const ImpactChangedFile* changed_files,
    int changed_file_count,
    const char* credential_type,
    const char* credential_key
) {
    return impact_analyzer_analyze_cancelable(repo_id, repo_url, branch, end_commit,
                                              changed_files, changed_file_count,
                                              credential_type, credential_key, NULL);
}

#endif /* !ATP_HAVE_LIBGIT2 */
