/**
 * @file impact_analysis_internal.h
 * 影响分析结果条目组装内部接口
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_ANALYSIS_INTERNAL_H
#define ATP_ENGINE_IMPACT_ANALYSIS_INTERNAL_H

#include "dependency_graph.h"
#include "impact_internal.h"
#include "impact_path_index.h"
#include "impact_result.h"

#ifdef __cplusplus
extern "C" {
#endif

#if defined(ATP_HAVE_LIBGIT2)

/** 证据缓冲区大小 */
#define IMPACT_EVIDENCE_BUFFER ATP_BUFFER_SIZE_SMALL

/**
 * 依赖种类对应的可读动词
 *
 * @param kind 依赖种类
 * @return 静态字符串
 */
const char* impact_dependency_verb(ImpactDependencyKind kind);

/**
 * 追加变更文件条目及符号条目
 *
 * @param builder 结果构建器
 * @param graph 依赖图
 * @param combined 路径索引
 * @param parsed 解析结果数组
 * @param seed 变更文件下标
 * @param change 变更文件行号输入
 * @param end_commit 请求的结束提交
 * @param anchor_fallback 锚点是否回退
 * @param resolved_revision 实际解析到的修订
 * @param symbol_total 符号计数
 * @return 0 成功，-1 内存不足
 */
int impact_append_changed_entries(ImpactResultBuilder* builder, const DependencyGraph* graph,
                                  const ImpactPathIndex* combined,
                                  const ImpactParsedFile* parsed, int seed,
                                  const ImpactChangedFile* change, const char* end_commit,
                                  int anchor_fallback, const char* resolved_revision,
                                  int* symbol_total);

/**
 * 追加受影响文件条目
 *
 * @param builder 结果构建器
 * @param graph 依赖图
 * @param combined 路径索引
 * @param parsed 解析结果数组
 * @param hits 闭包命中
 * @param hit_count 命中数量
 * @param is_changed 变更文件标记
 * @param seeds 变更文件下标
 * @param seed_count 变更文件数量
 * @param emitted_count 已输出条目计数
 * @return 0 成功，-1 内存不足
 */
int impact_append_impacted_entries(ImpactResultBuilder* builder, const DependencyGraph* graph,
                                   const ImpactPathIndex* combined,
                                   const ImpactParsedFile* parsed,
                                   const DependencyGraphHit* hits, int hit_count,
                                   const int* is_changed, const int* seeds, int seed_count,
                                   int* emitted_count);

#endif /* ATP_HAVE_LIBGIT2 */

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_ANALYSIS_INTERNAL_H */
