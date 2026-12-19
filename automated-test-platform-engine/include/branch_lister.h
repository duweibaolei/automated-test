/**
 * @file branch_lister.h
 * 远端分支枚举模块接口
 * <p>
 * 只负责枚举远端仓库分支，不做 diff、不做影响分析。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_BRANCH_LISTER_H
#define ATP_ENGINE_BRANCH_LISTER_H

#include "types/branch_types.h"

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 枚举远端仓库分支
 * <p>
 * 未启用 libgit2 时返回 501，不返回伪造的空列表。
 * </p>
 *
 * @param repo_url 仓库URL
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @return 分支枚举结果
 */
BranchListResult branch_lister_list(const char* repo_url,
                                    const char* credential_type,
                                    const char* credential_key);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_BRANCH_LISTER_H */
