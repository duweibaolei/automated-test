/**
 * @file impact_analyzer.c
 * 影响分析模块入口
 * <p>
 * 只负责参数校验、取消前置检查与准备/执行阶段编排；仓库访问、源码解析、
 * 依赖图与结果条目分别由 analysis、repo、parser、graph 与 entries 模块承担。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_analyzer.h"
#include "common/engine_messages.h"
#include "common/engine_status.h"
#include "impact_constants.h"
#include "impact_error.h"

#if defined(ATP_HAVE_LIBGIT2)

#include "analysis/impact_analysis_state.h"

/**
 * 执行影响范围分析
 *
 * @param repo_id 仓库ID
 * @param repo_url 仓库URL
 * @param branch 分支名称
 * @param end_commit 结束提交（可为 NULL，作为优先修订）
 * @param changed_files 变更文件列表（含行号）
 * @param changed_file_count 变更文件数量
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @return 影响分析结果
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

/**
 * 执行影响范围分析，支持取消
 *
 * @param repo_id 仓库ID
 * @param repo_url 仓库URL
 * @param branch 分支名称
 * @param end_commit 结束提交（可为 NULL，作为优先修订）
 * @param changed_files 变更文件列表（含行号）
 * @param changed_file_count 变更文件数量
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param cancel_token 取消令牌
 * @return 影响分析结果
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
    ImpactAnalysisState state;
    ImpactResult result;
    int error_code = ENGINE_INTERNAL_ERROR;
    const char* error_message = "内存不足或内部错误";

    // 进入耗时流程前先响应已到达的取消
    if (atp_cancel_requested(cancel_token) != 0) {
        return impact_make_error(ENGINE_REQUEST_CANCELLED, ATP_ENGINE_MSG_REQUEST_CANCELLED);
    }
    if (repo_url == NULL || repo_url[0] == '\0') {
        return impact_make_error(ENGINE_BAD_REQUEST, ATP_ENGINE_MSG_REPO_URL_REQUIRED);
    }
    if (changed_files == NULL || changed_file_count <= 0) {
        return impact_make_error(ENGINE_BAD_REQUEST, "变更文件列表不能为空");
    }
    if (changed_file_count > IMPACT_MAX_CHANGED) {
        changed_file_count = IMPACT_MAX_CHANGED;
    }

    impact_analysis_state_init(&state);
    if (impact_analysis_prepare(&state, repo_id, repo_url, branch, end_commit,
                                changed_files, changed_file_count, credential_type,
                                credential_key, cancel_token, &error_code,
                                &error_message) != 0) {
        result = impact_make_error(error_code, error_message);
    } else if (impact_analysis_execute(&state, changed_files, &result) != 0) {
        result = impact_make_error(ENGINE_INTERNAL_ERROR, "内存不足或内部错误");
    }
    impact_analysis_state_release(&state);
    return result;
}

#endif /* ATP_HAVE_LIBGIT2 */
