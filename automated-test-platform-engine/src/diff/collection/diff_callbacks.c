/**
 * @file diff_callbacks.c
 * Diff 遍历回调与结果收集器实现
 * <p>
 * 从 diff_engine.c 迁出，只包含三级回调与补丁采集，不含 clone/revparse/编排。
 * </p>
 *
 * @Author ByDWL
 */

#include "diff_callbacks.h"
#include "common/string/engine_string.h"
#include "common/engine_constants.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <stdlib.h>
#include <string.h>

/** 每个文件变更行号数组的初始容量（仅 diff 模块内部使用） */
#define DIFF_INITIAL_LINE_CAPACITY 16

/** 每个文件补丁缓冲区初始容量（仅 diff 模块内部使用） */
#define DIFF_INITIAL_PATCH_CAPACITY 1024

/**
 * 把 libgit2 变更状态映射为字符串
 *
 * 返回静态字符串，复制后再交给调用方
 *
 * @param status 变更状态
 * @return 变更类型名称
 */
static const char *diff_status_name(git_delta_t status) {
  switch (status) {
  case GIT_DELTA_ADDED:
    return "added";
  case GIT_DELTA_DELETED:
    return "deleted";
  case GIT_DELTA_RENAMED:
    return "renamed";
  case GIT_DELTA_COPIED:
    return "copied";
  case GIT_DELTA_TYPECHANGE:
    return "typechange";
  case GIT_DELTA_MODIFIED:
    return "modified";
  default:
    return "modified";
  }
}

/**
 * 追加一个变更行号
 *
 * @param values 行号数组指针
 * @param count 当前数量指针
 * @param capacity 数组容量指针（会被更新）
 * @param line_number 行号
 * @return 0 成功，-1 内存不足
 */
static int diff_append_line(int **values, int *count, int *capacity,
                            int line_number) {
  int new_capacity;
  int *resized;

  if (*count >= *capacity) {
    new_capacity =
        (*capacity == 0) ? DIFF_INITIAL_LINE_CAPACITY : (*capacity * 2);
    resized = (int *)realloc(*values, (size_t)new_capacity * sizeof(int));
    if (resized == NULL) {
      return -1;
    }
    *values = resized;
    *capacity = new_capacity;
  }

  (*values)[*count] = line_number;
  *count += 1;
  return 0;
}

/**
 * 追加一整行补丁文本
 * <p>
 * 这里只执行单文件 256KB 上限的整行判定：超限时置截断标记并整行丢弃，
 * 保证补丁始终以完整行为单位。单次 2MB 总量预算在遍历结束后按
 * additions+deletions 降序统一分配（见 diff_collector_apply_total_budget）。
 * </p>
 *
 * @param file 文件差异
 * @param capacity 缓冲区容量指针（会被更新）
 * @param collector 收集器
 * @param prefix 行前缀（"+"、"-"、" " 或空串）
 * @param content 行内容（可为 NULL）
 * @param content_length 行内容长度
 * @param add_newline 是否需要补换行
 * @return 0 已写入或已截断，-1 内存不足
 */
static int diff_append_patch(FileDiff *file, int *capacity,
                             DiffCollector *collector, const char *prefix,
                             const char *content, size_t content_length,
                             int add_newline) {
  const size_t prefix_length = strlen(prefix);
  const size_t length = prefix_length + content_length + (add_newline != 0 ? 1U : 0U);
  size_t needed;
  int new_capacity;
  char *resized;

  if (length == 0) {
    return 0;
  }

  // 单文件超限按行边界整行丢弃并置标记，不静默丢内容
  if ((size_t)file->patch_length + length > (size_t)ATP_DIFF_PATCH_FILE_LIMIT) {
    file->patch_truncated = 1;
    collector->patch_truncated = 1;
    return 0;
  }

  needed = (size_t)file->patch_length + length + 1;
  if (needed > (size_t)*capacity) {
    new_capacity = (*capacity == 0) ? DIFF_INITIAL_PATCH_CAPACITY : *capacity;
    while ((size_t)new_capacity < needed) {
      new_capacity *= 2;
    }
    resized = (char *)realloc(file->patch, (size_t)new_capacity);
    if (resized == NULL) {
      return -1;
    }
    file->patch = resized;
    *capacity = new_capacity;
  }

  memcpy(file->patch + file->patch_length, prefix, prefix_length);
  if (content != NULL && content_length > 0) {
    memcpy(file->patch + file->patch_length + prefix_length, content,
           content_length);
  }
  file->patch_length += (int)length;
  if (add_newline != 0) {
    file->patch[file->patch_length - 1] = '\n';
  }
  file->patch[file->patch_length] = '\0';
  collector->patch_total_bytes += length;

  return 0;
}

/**
 * 文件级回调：登记一个差异条目
 *
 * @param delta 差异条目
 * @param progress 进度
 * @param payload 收集器
 * @return 0 继续，-1 中止
 */
int diff_file_cb(const git_diff_delta *delta, float progress, void *payload) {
  DiffCollector *collector = (DiffCollector *)payload;
  FileDiff *file;
  const char *path;
  const char *change_type;

  (void)progress;

  // 逐文件检查取消：大仓库遍历期间可被取消或超时中断
  if (atp_cancel_requested(collector->cancel_token) != 0) {
    collector->cancelled = 1;
    return -1;
  }

  if (collector->current_index >= collector->file_count) {
    return 0;
  }

  file = &collector->files[collector->current_index];
  path = (delta->status == GIT_DELTA_DELETED) ? delta->old_file.path
                                              : delta->new_file.path;
  if (path == NULL) {
    path = delta->old_file.path;
  }
  change_type = diff_status_name(delta->status);

  file->file_path = atp_strdup(path != NULL ? path : "");
  file->change_type = atp_strdup(change_type);
  file->additions = 0;
  file->deletions = 0;
  file->changed_lines = NULL;
  file->changed_line_count = 0;
  file->added_lines = NULL;
  file->added_line_count = 0;
  file->removed_lines = NULL;
  file->removed_line_count = 0;
  file->patch = NULL;
  file->patch_length = 0;
  file->patch_truncated = 0;

  collector->current_index += 1;

  if (file->file_path == NULL || file->change_type == NULL) {
    collector->failed = 1;
    return -1;
  }

  return 0;
}

/**
 * Hunk 级回调：把 @@ 头写入补丁
 *
 * @param delta 差异条目
 * @param hunk Hunk 描述
 * @param payload 收集器
 * @return 0 继续，-1 中止
 */
int diff_hunk_cb(const git_diff_delta *delta, const git_diff_hunk *hunk,
                 void *payload) {
  DiffCollector *collector = (DiffCollector *)payload;
  FileDiff *file;
  size_t header_length;
  int add_newline;

  if (collector->failed) {
    return -1;
  }
  if (collector->current_index <= 0) {
    return 0;
  }
  // 二进制文件不输出补丁，避免把二进制内容写成乱码
  if ((delta->flags & GIT_DIFF_FLAG_BINARY) != 0) {
    return 0;
  }
  if (hunk == NULL || hunk->header == NULL || hunk->header_len <= 0) {
    return 0;
  }

  file = &collector->files[collector->current_index - 1];
  header_length = (size_t)hunk->header_len;
  add_newline = (hunk->header[header_length - 1] != '\n') ? 1 : 0;
  if (diff_append_patch(
          file, &collector->patch_capacities[collector->current_index - 1],
          collector, "", hunk->header, header_length, add_newline) != 0) {
    collector->failed = 1;
    return -1;
  }

  return 0;
}

/**
 * 解析行前缀并累计增删计数
 *
 * @param file 文件差异
 * @param line 行数据
 * @return 补丁行前缀，未知类型返回 NULL
 */
static const char *diff_line_prefix(FileDiff *file, const git_diff_line *line) {
  switch (line->origin) {
  case GIT_DIFF_LINE_ADDITION:
    file->additions += 1;
    return "+";
  case GIT_DIFF_LINE_DELETION:
    file->deletions += 1;
    return "-";
  case GIT_DIFF_LINE_CONTEXT:
    return " ";
  case GIT_DIFF_LINE_ADD_EOFNL:
  case GIT_DIFF_LINE_DEL_EOFNL:
  case GIT_DIFF_LINE_CONTEXT_EOFNL:
    return "";
  default:
    return NULL;
  }
}

/**
 * 记录真实增删行号到对应数组
 *
 * @param collector 收集器
 * @param file 文件差异
 * @param line 行数据
 * @param origin 当前文件下标
 * @return 0 成功，-1 内存不足
 */
static int diff_record_line_numbers(DiffCollector *collector, FileDiff *file,
                                    const git_diff_line *line, int origin) {
  int line_number;

  if (line->origin != GIT_DIFF_LINE_ADDITION &&
      line->origin != GIT_DIFF_LINE_DELETION) {
    return 0;
  }
  line_number = (line->origin == GIT_DIFF_LINE_ADDITION) ? line->new_lineno
                                                         : line->old_lineno;
  if (line_number <= 0) {
    return 0;
  }
  if (diff_append_line(&file->changed_lines, &file->changed_line_count,
                       &collector->capacities[origin], line_number) != 0) {
    return -1;
  }
  // 新增与删除分别落到独立数组，避免下游把旧文件行号误用于新版本树
  if (line->origin == GIT_DIFF_LINE_ADDITION) {
    return diff_append_line(&file->added_lines, &file->added_line_count,
                            &collector->added_capacities[origin], line_number);
  }
  return diff_append_line(&file->removed_lines, &file->removed_line_count,
                          &collector->removed_capacities[origin], line_number);
}

/**
 * 把单行内容写入补丁缓冲区
 *
 * @param collector 收集器
 * @param file 文件差异
 * @param line 行数据
 * @param origin 当前文件下标
 * @param prefix 行前缀
 * @return 0 成功，-1 内存不足
 */
static int diff_record_patch_line(DiffCollector *collector, FileDiff *file,
                                  const git_diff_line *line, int origin,
                                  const char *prefix) {
  const size_t content_length =
      (line->content != NULL && line->content_len > 0) ? (size_t)line->content_len : 0;
  const int add_newline =
      (content_length == 0 || line->content[content_length - 1] != '\n') ? 1 : 0;

  return diff_append_patch(file, &collector->patch_capacities[origin], collector,
                           prefix, line->content, content_length, add_newline);
}

/**
 * 行级回调：统计增删行、记录行号并累积补丁文本
 *
 * 新增行记录新文件行号，删除行记录旧文件行号；补丁保留上下文行，
 * 行内容为空时只输出前缀与换行，缺失结尾换行时补一个换行，避免半截行。
 *
 * @param delta 差异条目
 * @param hunk Hunk 描述
 * @param line 行数据
 * @param payload 收集器
 * @return 0 继续，-1 中止
 */
int diff_line_cb(const git_diff_delta *delta, const git_diff_hunk *hunk,
                 const git_diff_line *line, void *payload) {
  DiffCollector *collector = (DiffCollector *)payload;
  FileDiff *file;
  const char *prefix;
  int origin;

  (void)hunk;
  if (collector->failed) {
    return -1;
  }
  if (collector->current_index <= 0) {
    return 0;
  }
  file = &collector->files[collector->current_index - 1];
  origin = collector->current_index - 1;

  prefix = diff_line_prefix(file, line);
  if (diff_record_line_numbers(collector, file, line, origin) != 0) {
    collector->failed = 1;
    return -1;
  }
  // 二进制内容不写补丁
  if (prefix == NULL || (delta->flags & GIT_DIFF_FLAG_BINARY) != 0) {
    return 0;
  }
  if (diff_record_patch_line(collector, file, line, origin, prefix) != 0) {
    collector->failed = 1;
    return -1;
  }
  return 0;
}

#endif /* ATP_HAVE_LIBGIT2 */
