/**
 * @file result_free.c
 * 结果内存释放工具实现
 * <p>
 * NULL 安全且幂等；释放后把指针与计数归零。
 * </p>
 *
 * @Author ByDWL
 */

#include "result_free.h"

#include <stdlib.h>

#include "common/cleanup/result_entry.h"

/**
 * 释放单条影响分析条目内部字段
 *
 * @param entry 条目指针，可为 NULL
 */
void impact_scope_entry_release(ScopeImpact *entry) {
  if (entry == NULL) {
    return;
  }
  if (entry->related_files != NULL) {
    for (int file_index = 0; file_index < entry->related_file_count; ++file_index) {
      free(entry->related_files[file_index]);
    }
    free(entry->related_files);
  }
  free(entry->scope_type);
  free(entry->scope_name);
  free(entry->scope_path);
  free(entry->impact_kind);
  free(entry->evidence);
}

/**
 * 释放 Diff 结果
 *
 * @param result Diff 结果指针（可为 NULL）
 */
void diff_result_free(DiffResult *result) {

  if (result == NULL) {
    return;
  }

  if (result->file_diffs != NULL) {
    for (int index = 0; index < result->file_diff_count; ++index) {
      free(result->file_diffs[index].file_path);
      free(result->file_diffs[index].change_type);
      free(result->file_diffs[index].changed_lines);
      free(result->file_diffs[index].added_lines);
      free(result->file_diffs[index].removed_lines);
      free(result->file_diffs[index].patch);
    }
    free(result->file_diffs);
  }

  result->file_diffs = NULL;
  result->file_diff_count = 0;
  result->patch_truncated = 0;
}

/**
 * 释放影响分析结果
 *
 * @param result 影响分析结果指针（可为 NULL）
 */
void impact_result_free(ImpactResult *result) {

  if (result == NULL) {
    return;
  }

  if (result->impacts != NULL) {
    for (int index = 0; index < result->impact_count; ++index) {
      impact_scope_entry_release(&result->impacts[index]);
    }
    free(result->impacts);
  }

  result->impacts = NULL;
  result->impact_count = 0;
}

/**
 * 释放分支枚举结果
 *
 * @param result 分支枚举结果指针（可为 NULL）
 */
void branch_list_result_free(BranchListResult *result) {

  if (result == NULL) {
    return;
  }

  if (result->branches != NULL) {
    for (int index = 0; index < result->branch_count; ++index) {
      free(result->branches[index].name);
    }
    free(result->branches);
  }

  result->branches = NULL;
  result->branch_count = 0;
  result->message = NULL;
}
