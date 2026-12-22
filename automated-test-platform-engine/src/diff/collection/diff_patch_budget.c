/**
 * @file diff_patch_budget.c
 * Diff 补丁权重、总预算裁剪与收集器释放实现
 * <p>
 * 从 diff_callbacks.c 迁出，不含 libgit2 遍历回调与补丁采集。
 * </p>
 *
 * @Author ByDWL
 */

#include "diff_patch_budget.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <stdlib.h>

#include "common/engine_status.h"
#include "common/engine_constants.h"
#include "result_free.h"

/**
 * 计算文件的补丁优先级权重
 *
 * @param file 文件差异
 * @return additions+deletions
 */
static int diff_patch_weight(const FileDiff *file) {
  return file->additions + file->deletions;
}

/**
 * 按变更规模降序生成文件下标序列
 *
 * @param collector 收集器
 * @param count 文件数量
 * @return 下标数组，内存不足返回 NULL
 */
static int *diff_patch_order(const DiffCollector *collector, int count) {
  int *order = (int *)malloc((size_t)count * sizeof(int));
  int index;
  int cursor;

  if (order == NULL) {
    return NULL;
  }
  for (index = 0; index < count; ++index) {
    order[index] = index;
  }
  // 插入排序：文件数通常很小，无需引入额外排序依赖
  for (index = 1; index < count; ++index) {
    const int current = order[index];
    const int weight = diff_patch_weight(&collector->files[current]);

    cursor = index - 1;
    while (cursor >= 0 &&
           diff_patch_weight(&collector->files[order[cursor]]) < weight) {
      order[cursor + 1] = order[cursor];
      --cursor;
    }
    order[cursor + 1] = current;
  }
  return order;
}

/**
 * 按剩余预算裁剪或丢弃单个文件补丁
 *
 * @param file 文件差异
 * @param remaining 剩余预算（会被更新）
 * @param budget_closed 预算关闭标记（会被更新）
 * @param retained 已保留字节数（会被更新）
 */
static void diff_patch_trim_file(FileDiff *file, size_t *remaining,
                                 int *budget_closed, size_t *retained) {
  size_t cut;

  if (file->patch == NULL || file->patch_length <= 0) {
    return;
  }
  if (*budget_closed == 0 && (size_t)file->patch_length <= *remaining) {
    *remaining -= (size_t)file->patch_length;
    *retained += (size_t)file->patch_length;
    return;
  }
  if (*budget_closed == 0) {
    cut = (*remaining < (size_t)file->patch_length) ? *remaining
                                                    : (size_t)file->patch_length;
    // 回退到最近的行边界；一行都放不下时整份放弃
    while (cut > 0 && file->patch[cut - 1] != '\n') {
      --cut;
    }
    if (cut > 0) {
      file->patch_length = (int)cut;
      file->patch[cut] = '\0';
      *retained += cut;
    } else {
      free(file->patch);
      file->patch = NULL;
      file->patch_length = 0;
    }
    *remaining = 0;
    *budget_closed = 1;
  } else {
    free(file->patch);
    file->patch = NULL;
    file->patch_length = 0;
  }
  file->patch_truncated = 1;
}

/**
 * 按 2MB 总量预算分配补丁
 * <p>
 * 按 additions+deletions 降序保留：预算内的文件整份保留；第一个超出预算的文件
 * 按行边界截断到剩余预算，后续低优先级文件整份放弃并置补丁截断标记。
 * 内存不足无法排序时退化为按遍历顺序分配，行为仍受同一上限约束。
 * </p>
 *
 * @param collector 收集器
 */
void diff_collector_apply_total_budget(DiffCollector *collector) {
  int *order;
  int count;
  int index;
  int budget_closed = 0;
  size_t remaining = (size_t)ATP_DIFF_PATCH_TOTAL_LIMIT;
  size_t retained = 0;

  if (collector == NULL || collector->files == NULL ||
      collector->file_count <= 0) {
    return;
  }
  count = collector->file_count;
  order = diff_patch_order(collector, count);
  for (index = 0; index < count; ++index) {
    // 排序内存不足时按遍历顺序分配，上限约束不变
    FileDiff *file = &collector->files[order != NULL ? order[index] : index];

    diff_patch_trim_file(file, &remaining, &budget_closed, &retained);
    if (file->patch_truncated != 0) {
      collector->patch_truncated = 1;
    }
  }
  free(order);
  collector->patch_total_bytes = retained;
}

/**
 * 释放收集器内的半成品结果
 *
 * @param collector 收集器（可为 NULL）
 */
void diff_collector_discard(DiffCollector *collector) {
  DiffResult partial;

  if (collector == NULL) {
    return;
  }

  partial.code = ENGINE_INTERNAL_ERROR;
  partial.message = NULL;
  partial.file_diffs = collector->files;
  partial.file_diff_count =
      (collector->files != NULL) ? collector->file_count : 0;
  partial.patch_truncated = collector->patch_truncated;

  // FileDiff 内部内存只有 diff_result_free 一份释放实现
  diff_result_free(&partial);

  free(collector->capacities);
  free(collector->added_capacities);
  free(collector->removed_capacities);
  free(collector->patch_capacities);
  collector->files = NULL;
  collector->capacities = NULL;
  collector->added_capacities = NULL;
  collector->removed_capacities = NULL;
  collector->patch_capacities = NULL;
  collector->patch_total_bytes = 0;
  collector->patch_truncated = 0;
  collector->file_count = 0;
  collector->current_index = 0;
  collector->failed = 0;
}

#else
/** 未启用 libgit2 时占位，避免空翻译单元告警 */
typedef int diff_patch_budget_not_built;
#endif /* ATP_HAVE_LIBGIT2 */
