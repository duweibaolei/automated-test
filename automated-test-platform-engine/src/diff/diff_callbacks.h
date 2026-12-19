/**
 * @file diff_callbacks.h
 * Diff 遍历回调与结果收集器（内部头文件）
 * <p>
 * 只负责 libgit2 diff 回调中的数据结构累积与补丁采集；
 * 补丁总预算裁剪和收集器释放由 diff_patch_budget 模块负责。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_DIFF_CALLBACKS_H
#define ATP_ENGINE_DIFF_CALLBACKS_H

#if defined(ATP_HAVE_LIBGIT2)

#include <stddef.h>

#include <git2.h>

#include "types/cancel_types.h"
#include "types/diff_types.h"

#ifdef __cplusplus
extern "C" {
#endif

/**
 * Diff 结果收集器
 */
typedef struct {
    FileDiff* files;        /**< 输出数组 */
    int* capacities;        /**< 每文件变更行数组容量 */
    int* added_capacities;  /**< 每文件新增行数组容量 */
    int* removed_capacities;/**< 每文件删除行数组容量 */
    int* patch_capacities;  /**< 每文件补丁缓冲区容量 */
    size_t patch_total_bytes;/**< 已写入补丁总字节数 */
    int patch_truncated;    /**< 是否有补丁被截断 */
    int file_count;         /**< 数组长度 */
    int current_index;      /**< 当前处理文件下标 */
    int failed;             /**< 内存失败标记 */
    int cancelled;          /**< 取消标记 */
    const AtpCancelToken* cancel_token; /**< 取消令牌，可为 NULL */
} DiffCollector;

/**
 * 文件级回调：登记一个差异条目
 *
 * @param delta 差异条目
 * @param progress 进度
 * @param payload 收集器
 * @return 0 继续，-1 中止
 */
int diff_file_cb(const git_diff_delta* delta, float progress, void* payload);

/**
 * Hunk 级回调：输出 @@ 头
 *
 * @param delta 差异条目
 * @param hunk Hunk 描述
 * @param payload 收集器
 * @return 0 继续，-1 中止
 */
int diff_hunk_cb(const git_diff_delta* delta, const git_diff_hunk* hunk, void* payload);

/**
 * 行级回调：统计新增/删除行数、记录行号并累积补丁文本
 *
 * @param delta 差异条目
 * @param hunk Hunk 描述
 * @param line 行数据
 * @param payload 收集器
 * @return 0 继续，-1 中止
 */
int diff_line_cb(const git_diff_delta* delta, const git_diff_hunk* hunk,
                 const git_diff_line* line, void* payload);

#ifdef __cplusplus
}
#endif

#endif /* ATP_HAVE_LIBGIT2 */

#endif /* ATP_ENGINE_DIFF_CALLBACKS_H */
