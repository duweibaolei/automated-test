/**
 * @file bridge.h
 * C/C++ 桥接层接口
 * <p>
 * 只负责把 gRPC 层参数转发给 C 业务模块，不承担内存释放或健康检查逻辑。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_BRIDGE_H
#define ATP_ENGINE_BRIDGE_H

#include "types/branch_types.h"
#include "types/cancel_types.h"
#include "types/diff_types.h"
#include "types/health_types.h"
#include "types/impact_types.h"

#ifdef __cplusplus
extern "C" {
#endif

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
DiffResult bridge_compute_diff(long long repo_id, const char *repo_url,
                               const char *branch, const char *start_commit,
                               const char *end_commit,
                               const char *credential_type,
                               const char *credential_key);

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
ImpactResult bridge_analyze_impact(long long repo_id, const char *repo_url,
                                   const char *branch, const char *end_commit,
                                   const ImpactChangedFile *changed_files,
                                   int changed_file_count,
                                   const char *credential_type,
                                   const char *credential_key);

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
                                      const char *credential_key);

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
 * @param cancel_token 取消令牌，可为 NULL
 * @return Diff 计算结果
 */
DiffResult bridge_compute_diff_cancelable(long long repo_id, const char *repo_url,
                                          const char *branch, const char *start_commit,
                                          const char *end_commit,
                                          const char *credential_type,
                                          const char *credential_key,
                                          const AtpCancelToken *cancel_token);

/**
 * 分析影响范围（支持取消）
 *
 * @param repo_id 仓库ID
 * @param repo_url 仓库URL
 * @param branch 分支名称
 * @param end_commit 结束提交（可为 NULL，作为优先修订）
 * @param changed_files 变更文件列表（含行号，可为 NULL）
 * @param changed_file_count 变更文件数量
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param cancel_token 取消令牌，可为 NULL
 * @return 影响分析结果
 */
ImpactResult bridge_analyze_impact_cancelable(long long repo_id, const char *repo_url,
                                              const char *branch, const char *end_commit,
                                              const ImpactChangedFile *changed_files,
                                              int changed_file_count,
                                              const char *credential_type,
                                              const char *credential_key,
                                              const AtpCancelToken *cancel_token);

/**
 * 引擎健康检查
 * <p>
 * 保证 gRPC 层访问 C 能力只经过本桥接层，不直接 include health.h。
 * </p>
 *
 * @return 健康检查结果
 */
HealthResult bridge_health_check(void);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_BRIDGE_H */
