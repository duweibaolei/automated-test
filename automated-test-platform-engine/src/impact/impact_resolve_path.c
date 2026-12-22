/**
 * @file impact_resolve_path.c
 * 依赖说明符通用路径解析实现
 * <p>
 * 只做路径目录、拼接规范化、唯一索引与精确/后缀查找，不包含语言规则。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_resolve_internal.h"

#include <string.h>

/**
 * 复制目录部分
 *
 * @param path 路径
 * @param buffer 输出缓冲区
 * @param capacity 容量
 */
void impact_resolve_copy_dirname(const char *path, char *buffer, size_t capacity) {

  buffer[0] = '\0';

  const char *slash = strrchr(path, '/');
  if (slash == NULL) {
    return;
  }

  {
    size_t length = (size_t)(slash - path);

    if (length >= capacity) {
      length = capacity - 1U;
    }
    memcpy(buffer, path, length);
    buffer[length] = '\0';
  }
}

/**
 * 取路径最后一段
 *
 * @param path 路径
 * @return 最后一段指针
 */
const char *impact_resolve_path_basename(const char *path) {
  if (path == NULL) {
    return "";
  }

  const char *slash = strrchr(path, '/');
  return slash == NULL ? path : slash + 1;
}

/**
 * 追加文本
 *
 * @param buffer 缓冲区
 * @param capacity 容量
 * @param length 当前长度
 * @param text 文本
 * @return 追加后的长度
 */
int impact_resolve_append_text(char *buffer, size_t capacity, int length,
                               const char *text) {
  size_t text_length = strlen(text);

  if (capacity == 0U) {
    return length;
  }
  const size_t available = capacity - 1U - (size_t)length;
  if (text_length > available) {
    text_length = available;
  }
  memcpy(buffer + length, text, text_length);
  length += (int)text_length;
  buffer[length] = '\0';

  return length;
}

/**
 * 分解合并路径的规范化段序列
 *
 * @param combined 合并路径
 * @param combined_length 合并路径长度
 * @param segment_starts 输出各段起始偏移
 * @param segment_lengths 输出各段长度
 * @return 规范化段数量
 */
static int resolve_collect_segments(const char *combined, size_t combined_length,
                                    int *segment_starts, int *segment_lengths) {
  const int max_segments =
      (int)(IMPACT_PATH_MAX_SEGMENTS > 0 ? IMPACT_PATH_MAX_SEGMENTS : 1);
  int segment_count = 0;
  size_t cursor = 0U;

  while (cursor < combined_length) {
    size_t start;
    size_t segment_length;

    while (cursor < combined_length && combined[cursor] == '/') {
      ++cursor;
    }
    if (cursor >= combined_length) {
      break;
    }
    start = cursor;
    while (cursor < combined_length && combined[cursor] != '/') {
      ++cursor;
    }
    segment_length = cursor - start;
    if (segment_length == 1U && combined[start] == '.') {
      continue;
    }
    if (segment_length == 2U && combined[start] == '.' &&
        combined[start + 1U] == '.') {
      if (segment_count > 0) {
        --segment_count;
      }
      continue;
    }
    if (segment_count < max_segments) {
      segment_starts[segment_count] = (int)start;
      segment_lengths[segment_count] = (int)segment_length;
      ++segment_count;
    }
  }
  return segment_count;
}

/**
 * 把规范化段序列写回输出缓冲区
 *
 * @param out 输出缓冲区
 * @param capacity 容量
 * @param combined 合并路径
 * @param segment_starts 段起始偏移数组
 * @param segment_lengths 段长度数组
 * @param segment_count 段数量
 */
static void resolve_write_segments(char *out, size_t capacity,
                                   const char *combined,
                                   const int *segment_starts,
                                   const int *segment_lengths,
                                   int segment_count) {
  int length = 0;
  int index;

  out[0] = '\0';
  for (index = 0; index < segment_count; ++index) {
    if (index > 0) {
      length = impact_resolve_append_text(out, capacity, length, "/");
    }
    if (length < (int)capacity - 1) {
      const int available = (int)capacity - 1 - length;
      const int copy_length = segment_lengths[index] < available
                                  ? segment_lengths[index]
                                  : available;

      memcpy(out + length, combined + segment_starts[index],
             (size_t)copy_length);
      length += copy_length;
      out[length] = '\0';
    }
  }
}

/**
 * 拼接并规范化路径
 *
 * @param base 基准目录
 * @param relative 相对路径
 * @param out 输出缓冲区
 * @param capacity 容量
 * @return 0 成功
 */
int impact_resolve_join_and_normalize(const char *base, const char *relative,
                                      char *out, size_t capacity) {
  char combined[IMPACT_PATH_CAPACITY];
  int segment_starts[IMPACT_PATH_MAX_SEGMENTS];
  int segment_lengths[IMPACT_PATH_MAX_SEGMENTS];
  int length = 0;
  int segment_count;

  if (capacity == 0U) {
    return -1;
  }
  combined[0] = '\0';
  if (base != NULL && base[0] != '\0') {
    length = impact_resolve_append_text(combined, sizeof(combined), 0, base);
    length = impact_resolve_append_text(combined, sizeof(combined), length, "/");
  }
  (void)impact_resolve_append_text(combined, sizeof(combined), length,
                                   relative != NULL ? relative : "");
  segment_count = resolve_collect_segments(combined, strlen(combined),
                                           segment_starts, segment_lengths);
  resolve_write_segments(out, capacity, combined, segment_starts,
                         segment_lengths, segment_count);
  return 0;
}

/**
 * 判断路径是否以指定目录相对路径结尾
 *
 * @param path 仓库路径
 * @param relative 相对路径
 * @return 匹配返回 1
 */
static int path_ends_with_relative(const char *path, const char *relative) {
  const size_t path_length = strlen(path);
  const size_t relative_length = strlen(relative);

  if (path_length == relative_length) {
    return strcmp(path, relative) == 0 ? 1 : 0;
  }
  if (path_length > relative_length &&
      path[path_length - relative_length - 1U] == '/' &&
      strcmp(path + path_length - relative_length, relative) == 0) {
    return 1;
  }

  return 0;
}

/**
 * 按唯一相对后缀解析（用于 Maven/Gradle 源码根目录）
 *
 * @param index 路径索引
 * @param relative 相对路径
 * @param out_indices 输出下标
 * @param count 当前数量
 * @param max_out 上限
 * @return 追加后的数量
 */
int impact_resolve_unique_suffix(const ImpactPathIndex *index,
                                 const char *relative, int *out_indices,
                                 int count, int max_out) {
  int match_count = 0;
  int match_index = -1;

  for (int cursor = 0; cursor < index->count; ++cursor) {
    if (!path_ends_with_relative(index->paths[cursor], relative)) {
      continue;
    }
    ++match_count;
    match_index = cursor;
    if (match_count > 1) {
      return count;
    }
  }

  if (match_count == 1) {
    count = impact_resolve_add_unique_index(out_indices, count, max_out,
                                             match_index);
  }

  return count;
}

/**
 * 追加上限内的唯一下标
 *
 * @param indices 下标数组
 * @param count 当前数量
 * @param max_count 最大数量
 * @param value 待追加下标
 * @return 追加后的数量
 */
int impact_resolve_add_unique_index(int *indices, int count, int max_count,
                                    int value) {
  if (value < 0 || count >= max_count) {
    return count;
  }
  for (int cursor = 0; cursor < count; ++cursor) {
    if (indices[cursor] == value) {
      return count;
    }
  }

  indices[count] = value;
  return count + 1;
}

/**
 * 尝试一个精确路径
 *
 * @param index 路径索引
 * @param path 候选路径
 * @param out_indices 输出下标
 * @param count 当前数量
 * @param max_out 上限
 * @return 追加后的数量
 */
int impact_resolve_exact_path(const ImpactPathIndex *index, const char *path,
                              int *out_indices, int count, int max_out) {
  const int found = impact_path_index_find(index, path);

  return impact_resolve_add_unique_index(out_indices, count, max_out, found);
}
