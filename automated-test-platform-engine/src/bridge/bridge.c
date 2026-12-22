/**
 * @file bridge.c
 * C/C++ 桥接层实现
 * <p>
 * 只负责把公开 C 桥接参数转换为统一调度请求并转发到引擎调度入口，
 * 不直接依赖任何业务模块，也不包含内存释放逻辑。
 * </p>
 *
 * @Author ByDWL
 */

#include "bridge.h"

#include "common/engine_status.h"
#include "runtime/engine_operations.h"
#include "runtime/engine_runtime.h"

/** 调度失败消息 */
static const char BRIDGE_DISPATCH_ERROR_MESSAGE[] = "统一调度入口不可用";

/**
 * 构造差异调度失败结果
 *
 * @return 错误结果
 */
static DiffResult bridge_diff_dispatch_error(void) {
  DiffResult result;

  result.code = ENGINE_INTERNAL_ERROR;
  result.message = BRIDGE_DISPATCH_ERROR_MESSAGE;
  result.file_diff_count = 0;
  result.file_diffs = NULL;
  result.patch_truncated = 0;
  return result;
}

/**
 * 构造影响分析调度失败结果
 *
 * @return 错误结果
 */
static ImpactResult bridge_impact_dispatch_error(void) {
  ImpactResult result;

  result.code = ENGINE_INTERNAL_ERROR;
  result.message = BRIDGE_DISPATCH_ERROR_MESSAGE;
  result.impact_count = 0;
  result.impacts = NULL;
  return result;
}

/**
 * 构造分支枚举调度失败结果
 *
 * @return 错误结果
 */
static BranchListResult bridge_branch_dispatch_error(void) {
  BranchListResult result;

  result.code = ENGINE_INTERNAL_ERROR;
  result.message = BRIDGE_DISPATCH_ERROR_MESSAGE;
  result.branches = NULL;
  result.branch_count = 0;
  return result;
}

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
  return bridge_compute_diff_cancelable(repo_id, repo_url, branch, start_commit,
                                        end_commit, credential_type, credential_key,
                                        NULL);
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
  return bridge_analyze_impact_cancelable(
      repo_id, repo_url, branch, end_commit, changed_files, changed_file_count,
      credential_type, credential_key, NULL);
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
  EngineBranchRequest request;
  BranchListResult result;

  request.repo_url = repo_url;
  request.credential_type = credential_type;
  request.credential_key = credential_key;
  if (engine_runtime_dispatch_default(ENGINE_OP_BRANCH_LIST, &request, &result) != 0) {
    return bridge_branch_dispatch_error();
  }
  return result;
}

/**
 * 引擎健康检查
 *
 * @return 健康检查结果
 */
HealthResult bridge_health_check(void) {
  EngineHealthRequest request;
  HealthResult result;

  request.reserved = 0;
  if (engine_runtime_dispatch_default(ENGINE_OP_HEALTH_CHECK, &request, &result) != 0) {
    result.healthy = 0;
    result.version = "";
    result.reason = BRIDGE_DISPATCH_ERROR_MESSAGE;
  }
  return result;
}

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
  EngineDiffRequest request;
  DiffResult result;

  request.repo_id = repo_id;
  request.repo_url = repo_url;
  request.branch = branch;
  request.start_commit = start_commit;
  request.end_commit = end_commit;
  request.credential_type = credential_type;
  request.credential_key = credential_key;
  request.cancel_token = cancel_token;
  if (engine_runtime_dispatch_default(ENGINE_OP_DIFF_COMPUTE, &request, &result) != 0) {
    return bridge_diff_dispatch_error();
  }
  return result;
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
  EngineImpactRequest request;
  ImpactResult result;

  request.repo_id = repo_id;
  request.repo_url = repo_url;
  request.branch = branch;
  request.end_commit = end_commit;
  request.changed_files = changed_files;
  request.changed_file_count = changed_file_count;
  request.credential_type = credential_type;
  request.credential_key = credential_key;
  request.cancel_token = cancel_token;
  if (engine_runtime_dispatch_default(ENGINE_OP_IMPACT_ANALYZE, &request, &result) != 0) {
    return bridge_impact_dispatch_error();
  }
  return result;
}
