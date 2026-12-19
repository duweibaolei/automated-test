/**
 * @file impact_analysis_graph.h
 * 影响分析仓库解析与依赖图构建内部接口
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_ANALYSIS_GRAPH_H
#define ATP_ENGINE_IMPACT_ANALYSIS_GRAPH_H

#include "dependency_graph.h"
#include "impact_internal.h"
#include "impact_path_index.h"
#include "impact_repo.h"
#include "types/cancel_types.h"

#ifdef __cplusplus
extern "C" {
#endif

#if defined(ATP_HAVE_LIBGIT2)

/**
 * 解析支持语言的仓库文件
 *
 * @param repo 仓库
 * @param combined 合并路径索引
 * @param is_real 真实仓库文件标记
 * @param parsed 解析结果数组
 * @param cancel_token 取消令牌，可为 NULL
 * @return 0 成功，-1 内存不足，-2 已取消
 */
int impact_parse_repository_files(ImpactRepo* repo, const ImpactPathIndex* combined,
                                  const int* is_real, ImpactParsedFile* parsed,
                                  const AtpCancelToken* cancel_token);

/**
 * 构建依赖图
 *
 * @param combined 合并路径索引
 * @param parsed 解析结果数组
 * @param graph 输出依赖图
 * @return 0 成功，-1 内存不足
 */
int impact_build_graph(const ImpactPathIndex* combined, const ImpactParsedFile* parsed,
                       DependencyGraph** graph);

#endif /* ATP_HAVE_LIBGIT2 */

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_ANALYSIS_GRAPH_H */
