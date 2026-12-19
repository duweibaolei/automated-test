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
  char buffer[IMPACT_PATH_CAPACITY];
  int count = 0;
  const size_t raw_length = strlen(specifier);

  if (raw_length == 0U) {
    return 0;
  }

  // 通配符 import a.b.*
  if (raw_length >= 2U && specifier[raw_length - 1U] == '*' &&
      specifier[raw_length - 2U] == '.') {
    char prefix[IMPACT_PATH_CAPACITY];
    int prefix_length = 0;
    int cursor;

    prefix[0] = '\0';
    for (cursor = 0; cursor < (int)raw_length - 2; ++cursor) {
      const char value = specifier[cursor] == '.' ? '/' : specifier[cursor];

      if (prefix_length < (int)sizeof(prefix) - 1) {
        prefix[prefix_length] = value;
        ++prefix_length;
        prefix[prefix_length] = '\0';
      }
    }

    for (cursor = 0; cursor < index->count && count < max_out; ++cursor) {
      const char *path = index->paths[cursor];
      const size_t prefix_size = (size_t)prefix_length;

      if (atp_starts_with(path, prefix) && path[prefix_size] == '/') {
        count = impact_resolve_add_unique_index(out_indices, count, max_out,
                                                 cursor);
      }
    }
    return count;
  }

  buffer[0] = '\0';
  int length = 0;
  for (size_t cursor = 0U; cursor < raw_length; ++cursor) {
    const char value = specifier[cursor] == '.' ? '/' : specifier[cursor];

    if (length < (int)sizeof(buffer) - 1) {
      buffer[length] = value;
      ++length;
      buffer[length] = '\0';
    }
  }
  length = impact_resolve_append_text(buffer, sizeof(buffer), length, ".java");

  // 精确匹配，最多回退两层以支持内部类
  for (int drop = 0; drop < 3 && count == 0; ++drop) {
    const int found = impact_path_index_find(index, buffer);

    if (found >= 0) {
      count = impact_resolve_add_unique_index(out_indices, count, max_out,
                                              found);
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

  // Maven/Gradle 源码根目录：按唯一相对后缀兜底
  if (count == 0) {
    char relative[IMPACT_PATH_CAPACITY];
    int relative_length = 0;

    relative[0] = '\0';
    for (length = 0; length < (int)raw_length; ++length) {
      const char value = specifier[length] == '.' ? '/' : specifier[length];

      if (relative_length < (int)sizeof(relative) - 1) {
        relative[relative_length] = value;
        ++relative_length;
        relative[relative_length] = '\0';
      }
    }
    (void)impact_resolve_append_text(relative, sizeof(relative),
                                     relative_length, ".java");
    count = impact_resolve_unique_suffix(index, relative, out_indices, count,
                                          max_out);
  }

  return count;
}
