/**
 * @file impact_repo_scan.h
 * 仓库树扫描与路径索引构建内部接口
 * <p>
 * 仅供 impact_repo 打开流程调用，不对外暴露。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_REPO_SCAN_H
#define ATP_ENGINE_IMPACT_REPO_SCAN_H

#include "impact_path_index.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <git2.h>

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 遍历仓库树并收集受支持语言的文件路径
 *
 * @param tree 分支树
 * @param paths 路径索引
 */
void impact_repo_collect_tree_paths(git_tree* tree, ImpactPathIndex* paths);

#ifdef __cplusplus
}
#endif

#endif /* ATP_HAVE_LIBGIT2 */

#endif /* ATP_ENGINE_IMPACT_REPO_SCAN_H */
