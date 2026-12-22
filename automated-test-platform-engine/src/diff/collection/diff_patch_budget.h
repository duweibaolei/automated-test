/**
 * @file diff_patch_budget.h
 * Diff 补丁总预算与收集器释放（内部头文件）
 * <p>
 * 依赖 diff_callbacks.h 中的收集器内部结构，不改变公共结果结构。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_DIFF_PATCH_BUDGET_H
#define ATP_ENGINE_DIFF_PATCH_BUDGET_H

#if defined(ATP_HAVE_LIBGIT2)

#include "diff_callbacks.h"

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 按 2MB 总量预算分配补丁
 * <p>
 * 按 additions+deletions 降序保留；第一个超预算文件按行边界截断，
 * 后续文件整份放弃并置补丁截断标记。
 * </p>
 *
 * @param collector 收集器
 */
void diff_collector_apply_total_budget(DiffCollector* collector);

/**
 * 释放收集器内的半成品结果
 * <p>
 * 委托 result_free 模块统一释放 FileDiff 内部内存，本函数只负责容量数组与指针归零。
 * </p>
 *
 * @param collector 收集器（可为 NULL）
 */
void diff_collector_discard(DiffCollector* collector);

#ifdef __cplusplus
}
#endif

#endif /* ATP_HAVE_LIBGIT2 */

#endif /* ATP_ENGINE_DIFF_PATCH_BUDGET_H */
