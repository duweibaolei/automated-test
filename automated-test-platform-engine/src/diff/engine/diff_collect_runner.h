/**
 * @file diff_collect_runner.h
 * Diff 遍历收集与总预算执行器
 * <p>
 * 只负责按差异条数初始化收集器、执行 libgit2 遍历、应用补丁总量预算并
 * 组装 DiffResult，不参与仓库访问与提交解析。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_DIFF_ENGINE_DIFF_COLLECT_RUNNER_H
#define ATP_ENGINE_DIFF_ENGINE_DIFF_COLLECT_RUNNER_H

#if defined(ATP_HAVE_LIBGIT2)

#include <git2.h>

#include "types/cancel_types.h"
#include "types/diff_types.h"

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 遍历差异并生成对外结果
 *
 * @param diff libgit2 差异句柄
 * @param delta_count 差异条目数量（大于 0）
 * @param cancel_token 取消令牌
 * @return Diff 计算结果
 */
DiffResult diff_collect_runner_execute(git_diff* diff, int delta_count,
                                       const AtpCancelToken* cancel_token);

#ifdef __cplusplus
}
#endif

#endif /* ATP_HAVE_LIBGIT2 */

#endif /* ATP_ENGINE_DIFF_ENGINE_DIFF_COLLECT_RUNNER_H */
