/**
 * @file result_free.h
 * 结果内存释放工具
 * <p>
 * 统一释放 DiffResult / ImpactResult / BranchListResult 内部动态内存，
 * NULL 安全且幂等。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_RESULT_FREE_H
#define ATP_ENGINE_RESULT_FREE_H

#include "types/branch_types.h"
#include "types/diff_types.h"
#include "types/impact_types.h"

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 释放 Diff 结果
 *
 * @param result Diff 结果指针（可为 NULL）
 */
void diff_result_free(DiffResult *result);

/**
 * 释放影响分析结果
 *
 * @param result 影响分析结果指针（可为 NULL）
 */
void impact_result_free(ImpactResult *result);

/**
 * 释放分支枚举结果
 *
 * @param result 分支枚举结果指针（可为 NULL）
 */
void branch_list_result_free(BranchListResult *result);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_RESULT_FREE_H */
