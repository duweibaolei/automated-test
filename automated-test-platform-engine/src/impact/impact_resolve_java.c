/**
 * @file impact_resolve_java.c
 * Java 依赖说明符路径解析
 *
 * @Author ByDWL
 */

#include "impact_resolve_internal.h"
#include "common/string/engine_string.h"

#include <string.h>

/**
 * 把点分说明符转换为斜杠相对路径
 *
 * @param specifier 说明符
 * @param length 说明符长度
 * @param buffer 输出缓冲区
 * @param size 缓冲区大小
 * @return 写入长度
 */
static int java_specifier_to_path(const char *specifier, size_t length,
                                  char *buffer, size_t size) {
  int written = 0;

  buffer[0] = '\0';
  for (size_t cursor = 0U; cursor < length; ++cursor) {
    const char value = specifier[cursor] == '.' ? '/' : specifier[cursor];

    if (written < (int)size - 1) {
      buffer[written] = value;
      ++written;
      buffer[written] = '\0';
    }
  }
  return written;
}

/**
 * 解析通配符 import（a.b.*）
 *
 * @param index 路径索引
 * @param specifier 说明符
 * @param raw_length 说明符长度
 * @param out_indices 输出下标
 * @param max_out 上限
 * @return 解析数量
 */
static int java_resolve_wildcard(const ImpactPathIndex *index,
                                 const char *specifier, size_t raw_length,
                                 int *out_indices, int max_out) {
  char prefix[IMPACT_PATH_CAPACITY];
  const int prefix_length =
      java_specifier_to_path(specifier, raw_length - 2U, prefix, sizeof(prefix));
  int count = 0;

  for (int cursor = 0; cursor < index->count && count < max_out; ++cursor) {
    const char *path = index->paths[cursor];
    const size_t prefix_size = (size_t)prefix_length;

    if (atp_starts_with(path, prefix) && path[prefix_size] == '/') {
      count = impact_resolve_add_unique_index(out_indices, count, max_out, cursor);
    }
  }
  return count;
}

/**
 * 精确匹配 Java 类文件，最多回退两层支持内部类
 *
 * @param index 路径索引
 * @param specifier 说明符
 * @param raw_length 说明符长度
 * @param out_indices 输出下标
 * @param max_out 上限
 * @return 解析数量
 */
static int java_resolve_exact(const ImpactPathIndex *index, const char *specifier,
                              size_t raw_length, int *out_indices, int max_out) {
  char buffer[IMPACT_PATH_CAPACITY];
  int count = 0;

  (void)java_specifier_to_path(specifier, raw_length, buffer, sizeof(buffer));
  (void)impact_resolve_append_text(buffer, sizeof(buffer), (int)strlen(buffer), ".java");
  for (int drop = 0; drop < 3 && count == 0; ++drop) {
    const int found = impact_path_index_find(index, buffer);

    if (found >= 0) {
      count = impact_resolve_add_unique_index(out_indices, count, max_out, found);
      break;
    }
    {
      char *slash = strrchr(buffer, '/');

      if (slash == NULL) {
        break;
      }
      *slash = '\0';
      (void)impact_resolve_append_text(buffer, sizeof(buffer),
                                       (int)strlen(buffer), ".java");
    }
  }
  return count;
}

/**
 * 解析 Java 说明符
 *
 * @param index 路径索引
 * @param specifier 说明符
 * @param out_indices 输出下标
 * @param max_out 上限
 * @return 解析数量
 */
int impact_resolve_java(const ImpactPathIndex *index, const char *specifier,
                        int *out_indices, int max_out) {
  const size_t raw_length = strlen(specifier);
  int count;

  if (raw_length == 0U) {
    return 0;
  }
  // 通配符 import a.b.*
  if (raw_length >= 2U && specifier[raw_length - 1U] == '*' &&
      specifier[raw_length - 2U] == '.') {
    return java_resolve_wildcard(index, specifier, raw_length, out_indices, max_out);
  }
  count = java_resolve_exact(index, specifier, raw_length, out_indices, max_out);
  // Maven/Gradle 源码根目录：按唯一相对后缀兜底
  if (count == 0) {
    char relative[IMPACT_PATH_CAPACITY];

    (void)java_specifier_to_path(specifier, raw_length, relative, sizeof(relative));
    (void)impact_resolve_append_text(relative, sizeof(relative),
                                     (int)strlen(relative), ".java");
    count = impact_resolve_unique_suffix(index, relative, out_indices, count, max_out);
  }
  return count;
}
