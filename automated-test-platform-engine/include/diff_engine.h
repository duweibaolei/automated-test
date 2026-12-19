/**
 * @file diff_engine.h
 * Diff 计算模块接口
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_DIFF_ENGINE_H
#define ATP_ENGINE_DIFF_ENGINE_H

#include "types/cancel_types.h"
#include "types/diff_types.h"

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 执行代码差异计算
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
DiffResult diff_engine_compute(long long repo_id, const char *repo_url,
                               const char *branch, const char *start_commit,
                               const char *end_commit,
                               const char *credential_type,
                               const char *credential_key);

/**
 * 执行代码差异计算，支持取消
 * <p>
 * 取消在克隆完成、差异遍历每个文件等检查点生效，命中后返回 499。
 * </p>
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
DiffResult diff_engine_compute_cancelable(long long repo_id, const char *repo_url,
                                          const char *branch, const char *start_commit,
                                          const char *end_commit,
                                          const char *credential_type,
                                          const char *credential_key,
                                          const AtpCancelToken *cancel_token);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_DIFF_ENGINE_H */
