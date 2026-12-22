/**
 * @file impact_analysis_state.h
 * 影响分析执行状态与阶段接口
 * <p>
 * 由 analyze 入口初始化并最终释放；prepare 阶段负责仓库、路径与解析准备，
 * execute 阶段负责依赖图、条目组装与结果消息，两阶段共享同一状态结构。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_ANALYSIS_IMPACT_ANALYSIS_STATE_H
#define ATP_ENGINE_IMPACT_ANALYSIS_IMPACT_ANALYSIS_STATE_H

#if defined(ATP_HAVE_LIBGIT2)

#include "dependency_graph.h"
#include "impact/impact_internal.h"
#include "impact/impact_path_index.h"
#include "impact/impact_repo.h"
#include "impact/impact_result.h"
#include "impact/routes/impact_routes.h"
#include "types/cancel_types.h"
#include "types/impact_types.h"

#ifdef __cplusplus
extern "C" {
#endif

/** 单次影响分析状态 */
typedef struct ImpactAnalysisState {
    ImpactResultBuilder builder;             /**< 结果构建器 */
    ImpactRouteMap route_map;                /**< 前端路由映射 */
    ImpactRepo* repo;                        /**< 仓库句柄 */
    ImpactPathIndex combined;                /**< 仓库与虚拟变更文件合并索引 */
    ImpactPathIndex virtuals;                /**< 不在仓库树中的变更路径 */
    ImpactParsedFile* parsed;                /**< 解析结果数组 */
    DependencyGraph* graph;                  /**< 依赖图 */
    DependencyGraphHit* hits;                /**< 反向闭包命中 */
    char** normalized;                       /**< 规范化后的变更路径 */
    int* changed_indices;                    /**< 变更文件在图中的下标 */
    int* is_real;                            /**< 真实仓库文件标记 */
    int* is_changed;                         /**< 变更文件标记 */
    int* seeds;                              /**< 反向闭包种子下标 */
    int changed_file_count;                  /**< 截断后的变更文件数量 */
    int combined_count;                      /**< 合并路径数量 */
    int seed_count;                          /**< 有效种子数量 */
    int skipped_count;                       /**< 跳过文件数量 */
    int symbol_total;                        /**< 符号条目计数 */
    int impacted_total;                      /**< 下游影响条目计数 */
    int hit_count;                           /**< 闭包命中数量 */
    int anchor_fallback;                     /**< 锚点是否回退 */
    const char* resolved_revision;           /**< 实际解析到的修订 */
    const char* requested_end_commit;        /**< 请求的结束提交 */
} ImpactAnalysisState;

/**
 * 初始化空状态
 *
 * @param state 状态
 */
void impact_analysis_state_init(ImpactAnalysisState* state);

/**
 * 释放状态持有的全部内存与句柄
 *
 * @param state 状态
 */
void impact_analysis_state_release(ImpactAnalysisState* state);

/**
 * 准备阶段：打开仓库、构建路由映射、解析源码并定位变更种子
 *
 * @param state 状态
 * @param repo_id 仓库 ID
 * @param repo_url 仓库 URL
 * @param branch 分支名称
 * @param end_commit 结束提交
 * @param changed_files 变更文件列表
 * @param changed_file_count 变更文件数量
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param cancel_token 取消令牌
 * @param out_code 失败时输出错误码
 * @param out_message 失败时输出错误消息
 * @return 0 成功，-1 失败
 */
int impact_analysis_prepare(ImpactAnalysisState* state,
                            long long repo_id,
                            const char* repo_url,
                            const char* branch,
                            const char* end_commit,
                            const ImpactChangedFile* changed_files,
                            int changed_file_count,
                            const char* credential_type,
                            const char* credential_key,
                            const AtpCancelToken* cancel_token,
                            int* out_code,
                            const char** out_message);

/**
 * 执行阶段：构建依赖图、组装条目并输出结果
 *
 * @param state 已准备完成的状态
 * @param changed_files 变更文件列表
 * @param result 输出影响分析结果
 * @return 0 成功，-1 内存不足或内部错误
 */
int impact_analysis_execute(ImpactAnalysisState* state,
                            const ImpactChangedFile* changed_files,
                            ImpactResult* result);

#ifdef __cplusplus
}
#endif

#endif /* ATP_HAVE_LIBGIT2 */

#endif /* ATP_ENGINE_IMPACT_ANALYSIS_IMPACT_ANALYSIS_STATE_H */
