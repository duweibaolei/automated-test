/**
 * @file impact_resolve_c.c
 * C/C++ 依赖说明符路径解析
 *
 * @Author ByDWL
 */

#include "impact_resolve_internal.h"

#include <string.h>

/**
 * 解析 C/C++ 说明符
 *
 * @param index 路径索引
 * @param from_path 依赖方路径
 * @param specifier 说明符
 * @param out_indices 输出下标
 * @param max_out 上限
 * @return 解析数量
 */
int impact_resolve_c(const ImpactPathIndex *index, const char *from_path,
                     const char *specifier, int *out_indices, int max_out) {
  char base[IMPACT_PATH_CAPACITY];
  char candidate[IMPACT_PATH_CAPACITY];
  int count = 0;

  impact_resolve_copy_dirname(from_path, base, sizeof(base));

  (void)impact_resolve_join_and_normalize(base, specifier, candidate,
                                          sizeof(candidate));
  count = impact_resolve_exact_path(index, candidate, out_indices, count,
                                    max_out);
  if (count > 0) {
    return count;
  }

  (void)impact_resolve_join_and_normalize("", specifier, candidate,
                                          sizeof(candidate));
  count = impact_resolve_exact_path(index, candidate, out_indices, count,
                                    max_out);
  if (count > 0) {
    return count;
  }

  // 唯一同名头文件兜底：仅在仓库内无歧义时接受
  {
    const char *target = impact_resolve_path_basename(specifier);
    int match_count = 0;
    int match_index = -1;

    for (int cursor = 0; cursor < index->count; ++cursor) {
      const char *path = index->paths[cursor];

      if (strcmp(impact_resolve_path_basename(path), target) != 0) {
        continue;
      }
      if (strchr(specifier, '/') != NULL) {
        const size_t spec_length = strlen(specifier);
        const size_t path_length = strlen(path);

        if (path_length < spec_length ||
            strcmp(path + path_length - spec_length, specifier) != 0) {
          continue;
        }
      }
      ++match_count;
      match_index = cursor;
      if (match_count > 1) {
        break;
      }
    }

    if (match_count == 1) {
      count = impact_resolve_add_unique_index(out_indices, count, max_out,
                                              match_index);
    }
  }

  return count;
}
