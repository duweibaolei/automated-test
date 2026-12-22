/**
 * @file diff_collect_runner.c
 * Diff 遍历收集与总预算执行器实现
 *
 * @Author ByDWL
 */

#include "diff/engine/diff_collect_runner.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <stdlib.h>
#include <string.h>

#include "common/engine_messages.h"
#include "common/engine_status.h"
#include "diff/collection/diff_callbacks.h"
#include "diff/collection/diff_patch_budget.h"
#include "diff/error/diff_error.h"
#include "git/git_error.h"

/** 成功消息（静态字符串） */
static const char ATP_DIFF_SUCCESS_MESSAGE[] = "已通过 libgit2 xdiff 完成差异计算";

/**
 * 初始化收集器与各动态数组
 *
 * @param collector 收集器
 * @param delta_count 差异条目数量
 * @param cancel_token 取消令牌
 * @return 0 成功，-1 内存不足
 */
static int diff_collector_prepare(DiffCollector* collector, int delta_count,
                                  const AtpCancelToken* cancel_token) {
    collector->files = (FileDiff*)calloc((size_t)delta_count, sizeof(FileDiff));
    collector->capacities = (int*)calloc((size_t)delta_count, sizeof(int));
    collector->added_capacities = (int*)calloc((size_t)delta_count, sizeof(int));
    collector->removed_capacities = (int*)calloc((size_t)delta_count, sizeof(int));
    collector->patch_capacities = (int*)calloc((size_t)delta_count, sizeof(int));
    collector->patch_total_bytes = 0;
    collector->patch_truncated = 0;
    collector->file_count = delta_count;
    collector->current_index = 0;
    collector->failed = 0;
    collector->cancelled = 0;
    collector->cancel_token = cancel_token;
    if (collector->files == NULL || collector->capacities == NULL ||
        collector->added_capacities == NULL ||
        collector->removed_capacities == NULL ||
        collector->patch_capacities == NULL) {
        return -1;
    }
    return 0;
}

/**
 * 把收集器结果所有权移交给 DiffResult
 *
 * @param collector 收集器
 * @param delta_count 差异条目数量
 * @param result 输出结果
 */
static void diff_collector_transfer(DiffCollector* collector, int delta_count,
                                    DiffResult* result) {
    free(collector->capacities);
    free(collector->added_capacities);
    free(collector->removed_capacities);
    free(collector->patch_capacities);
    collector->capacities = NULL;
    collector->added_capacities = NULL;
    collector->removed_capacities = NULL;
    collector->patch_capacities = NULL;

    result->file_diffs = collector->files;
    result->file_diff_count = delta_count;
    result->patch_truncated = collector->patch_truncated;
    collector->files = NULL;
}

/**
 * 遍历差异并生成对外结果
 *
 * @param diff libgit2 差异句柄
 * @param delta_count 差异条目数量（大于 0）
 * @param cancel_token 取消令牌
 * @return Diff 计算结果
 */
DiffResult diff_collect_runner_execute(git_diff* diff, int delta_count,
                                       const AtpCancelToken* cancel_token) {
    DiffCollector collector;
    DiffResult result;
    int rc;

    memset(&collector, 0, sizeof(collector));
    result.code = ENGINE_OK;
    result.message = ATP_DIFF_SUCCESS_MESSAGE;
    result.file_diff_count = 0;
    result.file_diffs = NULL;
    result.patch_truncated = 0;
    if (diff_collector_prepare(&collector, delta_count, cancel_token) != 0) {
        diff_collector_discard(&collector);
        return diff_make_error(ENGINE_INTERNAL_ERROR, "构建差异结果时内存不足");
    }

    rc = git_diff_foreach(diff, diff_file_cb, NULL, diff_hunk_cb, diff_line_cb,
                          &collector);
    if (collector.cancelled != 0) {
        diff_collector_discard(&collector);
        return diff_make_error(ENGINE_REQUEST_CANCELLED, ATP_ENGINE_MSG_REQUEST_CANCELLED);
    }
    if (rc != 0 || collector.failed != 0) {
        diff_collector_discard(&collector);
        return diff_make_error(ENGINE_INTERNAL_ERROR,
                               git_set_error("差异遍历失败：%s", git_last_error_detail()));
    }

    // 遍历结束后按变更规模降序分配 2MB 总量预算
    diff_collector_apply_total_budget(&collector);
    // 所有权移交调用方：收集器指针置空，清理出口不再释放
    diff_collector_transfer(&collector, delta_count, &result);
    return result;
}

#else
/** 未启用 libgit2 时占位，避免空翻译单元告警 */
typedef int diff_collect_runner_not_built;
#endif /* ATP_HAVE_LIBGIT2 */
