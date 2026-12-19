/**
 * @file impact_analyzer.h
 * 影响分析模块接口
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_ANALYZER_H
#define ATP_ENGINE_IMPACT_ANALYZER_H

#include "types/cancel_types.h"
#include "types/impact_types.h"

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 执行影响范围分析
 *
 * @param repo_id 仓库ID
 * @param repo_url 仓库URL
 * @param branch 分支名称
 * @param end_commit 结束提交（可为 NULL，作为优先修订）
 * @param changed_files 变更文件列表（含新增/删除行号，可为 NULL）
 * @param changed_file_count 变更文件数量
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @return 影响分析结果
 */
ImpactResult impact_analyzer_analyze(long long repo_id, const char *repo_url,
                                     const char *branch, const char *end_commit,
                                     const ImpactChangedFile *changed_files,
                                     int changed_file_count,
                                     const char *credential_type,
                                     const char *credential_key);

/**
 * 执行影响范围分析，支持取消
 * <p>
 * 取消在克隆完成与逐文件解析循环中生效，命中后返回 499。
 * </p>
 *
 * @param repo_id 仓库ID
 * @param repo_url 仓库URL
 * @param branch 分支名称
 * @param end_commit 结束提交（可为 NULL，作为优先修订）
 * @param changed_files 变更文件列表（含新增/删除行号，可为 NULL）
 * @param changed_file_count 变更文件数量
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param cancel_token 取消令牌，可为 NULL
 * @return 影响分析结果
 */
ImpactResult impact_analyzer_analyze_cancelable(long long repo_id, const char *repo_url,
                                                const char *branch, const char *end_commit,
                                                const ImpactChangedFile *changed_files,
                                                int changed_file_count,
                                                const char *credential_type,
                                                const char *credential_key,
                                                const AtpCancelToken *cancel_token);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_ANALYZER_H */
