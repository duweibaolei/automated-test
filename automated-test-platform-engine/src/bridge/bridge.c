/**
 * @file bridge.c
 * C/C++ 桥接层实现
 * <p>
 * 只做参数转发，不包含内存释放或健康检查逻辑。
 * </p>
 *
 * @Author ByDWL
 */

#include "bridge.h"
#include "branch_lister.h"
#include "diff_engine.h"
#include "health.h"
#include "impact_analyzer.h"

/**
 * 计算代码差异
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
DiffResult bridge_compute_diff(const long long repo_id, const char *repo_url,
                               const char *branch, const char *start_commit,
                               const char *end_commit,
                               const char *credential_type,
                               const char *credential_key) {
  return diff_engine_compute(repo_id, repo_url, branch, start_commit,
                             end_commit, credential_type, credential_key);
}

/**
 * 分析影响范围
 *
 * @param repo_id 仓库ID
 * @param repo_url 仓库URL
 * @param branch 分支名称
 * @param end_commit 结束提交（可为 NULL，作为优先修订）
 * @param changed_files 变更文件列表（含行号，可为 NULL）
 * @param changed_file_count 变更文件数量
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @return 影响分析结果
 */
ImpactResult bridge_analyze_impact(const long long repo_id,
                                   const char *repo_url, const char *branch,
                                   const char *end_commit,
                                   const ImpactChangedFile *changed_files,
                                   const int changed_file_count,
                                   const char *credential_type,
                                   const char *credential_key) {
  return impact_analyzer_analyze(repo_id, repo_url, branch, end_commit,
                                 changed_files, changed_file_count,
                                 credential_type, credential_key);
}

/**
 * 枚举仓库远端分支
 *
 * @param repo_url 仓库URL
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @return 分支枚举结果
 */
BranchListResult bridge_list_branches(const char *repo_url,
                                      const char *credential_type,
                                      const char *credential_key) {
  return branch_lister_list(repo_url, credential_type, credential_key);
}

/**
 * 引擎健康检查
 *
 * @return 健康检查结果
 */
HealthResult bridge_health_check(void) { return engine_health_check(); }

/**
 * 计算代码差异（支持取消）
 *
 * @param repo_id 仓库ID
 * @param repo_url 仓库URL
 * @param branch 分支名称
 * @param start_commit 起始提交
 * @param end_commit 结束提交
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param cancel_token 取消令牌
 * @return Diff 计算结果
 */
DiffResult bridge_compute_diff_cancelable(const long long repo_id, const char *repo_url,
                                          const char *branch, const char *start_commit,
                                          const char *end_commit,
                                          const char *credential_type,
                                          const char *credential_key,
                                          const AtpCancelToken *cancel_token) {
  return diff_engine_compute_cancelable(repo_id, repo_url, branch, start_commit,
                                        end_commit, credential_type,
                                        credential_key, cancel_token);
}

/**
 * 分析影响范围（支持取消）
 *
 * @param repo_id 仓库ID
 * @param repo_url 仓库URL
 * @param branch 分支名称
 * @param end_commit 结束提交
 * @param changed_files 变更文件列表
 * @param changed_file_count 变更文件数量
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param cancel_token 取消令牌
 * @return 影响分析结果
 */
ImpactResult bridge_analyze_impact_cancelable(const long long repo_id,
                                              const char *repo_url, const char *branch,
                                              const char *end_commit,
                                              const ImpactChangedFile *changed_files,
                                              const int changed_file_count,
                                              const char *credential_type,
                                              const char *credential_key,
                                              const AtpCancelToken *cancel_token) {
  return impact_analyzer_analyze_cancelable(
      repo_id, repo_url, branch, end_commit, changed_files, changed_file_count,
      credential_type, credential_key, cancel_token);
}
