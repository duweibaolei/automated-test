/**
 * @file impact_resolve_script.c
 * TS/JS 依赖说明符路径解析
 *
 * @Author ByDWL
 */

#include "impact_resolve_internal.h"

#include <string.h>

/**
 * 按扩展名候选尝试路径
 *
 * @param index 路径索引
 * @param base_path 不带扩展名的路径
 * @param out_indices 输出下标
 * @param count 当前数量
 * @param max_out 上限
 * @return 追加后的数量
 */
int impact_resolve_script_path(const ImpactPathIndex *index,
                               const char *base_path, int *out_indices,
                               int count, int max_out) {
  static const char *const EXTENSIONS[] = {".ts",  ".tsx", ".js", ".jsx",
                                           ".mjs", ".cjs", ".vue"};
  count = impact_resolve_exact_path(index, base_path, out_indices, count,
                                    max_out);
  for (int cursor = 0; cursor < (int)(sizeof(EXTENSIONS) / sizeof(EXTENSIONS[0]));
       ++cursor) {
    char candidate[IMPACT_PATH_CAPACITY];

    candidate[0] = '\0';
    (void)impact_resolve_append_text(candidate, sizeof(candidate), 0,
                                     base_path);
    (void)impact_resolve_append_text(candidate, sizeof(candidate),
                                     (int)strlen(candidate),
                                     EXTENSIONS[cursor]);
    count = impact_resolve_exact_path(index, candidate, out_indices, count,
                                      max_out);

    candidate[0] = '\0';
    (void)impact_resolve_append_text(candidate, sizeof(candidate), 0,
                                     base_path);
    (void)impact_resolve_append_text(candidate, sizeof(candidate),
                                     (int)strlen(candidate), "/index");
    (void)impact_resolve_append_text(candidate, sizeof(candidate),
                                     (int)strlen(candidate),
                                     EXTENSIONS[cursor]);
    count = impact_resolve_exact_path(index, candidate, out_indices, count,
                                      max_out);
  }

  return count;
}

/**
 * 解析 TS/JS 说明符
 *
 * @param index 路径索引
 * @param from_path 依赖方路径
 * @param specifier 说明符
 * @param out_indices 输出下标
 * @param max_out 上限
 * @return 解析数量
 */
int impact_resolve_script(const ImpactPathIndex *index, const char *from_path,
                          const char *specifier, int *out_indices,
                          int max_out) {
  char joined[IMPACT_PATH_CAPACITY];

  if (specifier[0] == '.') {
    char base[IMPACT_PATH_CAPACITY];

    impact_resolve_copy_dirname(from_path, base, sizeof(base));
    (void)impact_resolve_join_and_normalize(base, specifier, joined,
                                            sizeof(joined));
    return impact_resolve_script_path(index, joined, out_indices, 0, max_out);
  }

  // 非相对说明符按仓库根目录尝试，包名不在仓库内时自然无结果
  (void)impact_resolve_join_and_normalize("", specifier, joined,
                                          sizeof(joined));
  return impact_resolve_script_path(index, joined, out_indices, 0, max_out);
}
