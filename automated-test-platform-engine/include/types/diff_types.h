/**
 * @file diff_types.h
 * Diff 模块公共数据结构
 * <p>
 * 内存约定
 * - file_path、change_type、changed_lines、patch、file_diffs 由被调用方分配，
 *   调用方必须使用 diff_result_free 释放。
 * - message 指向静态字符串，禁止释放。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_DIFF_TYPES_H
#define ATP_ENGINE_DIFF_TYPES_H

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 文件差异
 */
typedef struct {
  char *file_path;        /**< 文件路径 */
  char *change_type;      /**< 变更类型 */
  int additions;          /**< 新增行数 */
  int deletions;          /**< 删除行数 */
  int *changed_lines;     /**< 变更行号数组（新旧行号混装） */
  int changed_line_count; /**< 变更行号数量 */
  int *added_lines;       /**< 新增行号数组（新文件行号） */
  int added_line_count;   /**< 新增行号数量 */
  int *removed_lines;     /**< 删除行号数组（旧文件行号） */
  int removed_line_count; /**< 删除行号数量 */
  char *patch;            /**< 补丁文本（NUL 结尾，可为 NULL） */
  int patch_length;       /**< 补丁字节数（不含结尾 NUL） */
  int patch_truncated;    /**< 该文件补丁是否被截断 */
} FileDiff;

/**
 * Diff 计算结果
 */
typedef struct {
  int code;             /**< 响应码 */
  const char *message;  /**< 响应消息（静态字符串） */
  int file_diff_count;  /**< 文件差异数量 */
  FileDiff *file_diffs; /**< 文件差异数组 */
  int patch_truncated;  /**< 是否有文件补丁被截断 */
} DiffResult;

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_DIFF_TYPES_H */
