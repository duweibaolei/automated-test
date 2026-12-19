/**
 * @file impact_resolve_vue.c
 * Vue 依赖说明符路径解析
 *
 * @Author ByDWL
 */

#include "impact_resolve_internal.h"

#include <string.h>

/**
 * 按扩展名候选做唯一相对后缀解析
 *
 * @param index 路径索引
 * @param base_path 不带扩展名的相对路径
 * @param out_indices 输出下标
 * @param count 当前数量
 * @param max_out 上限
 * @return 追加后的数量
 */
static int resolve_suffix_with_extensions(const ImpactPathIndex *index,
                                          const char *base_path,
                                          int *out_indices, int count,
                                          int max_out) {
  static const char *const EXTENSIONS[] = {".ts", ".tsx", ".js", ".jsx",
                                           ".vue"};
  char candidate[IMPACT_PATH_CAPACITY];

  count = impact_resolve_unique_suffix(index, base_path, out_indices, count,
                                       max_out);

  for (int cursor = 0; cursor < (int)(sizeof(EXTENSIONS) / sizeof(EXTENSIONS[0]));
       ++cursor) {
    candidate[0] = '\0';
    (void)impact_resolve_append_text(candidate, sizeof(candidate), 0,
                                     base_path);
    (void)impact_resolve_append_text(candidate, sizeof(candidate),
                                     (int)strlen(candidate),
                                     EXTENSIONS[cursor]);
    count = impact_resolve_unique_suffix(index, candidate, out_indices, count,
                                         max_out);

    candidate[0] = '\0';
    (void)impact_resolve_append_text(candidate, sizeof(candidate), 0,
                                     base_path);
    (void)impact_resolve_append_text(candidate, sizeof(candidate),
                                     (int)strlen(candidate), "/index");
    (void)impact_resolve_append_text(candidate, sizeof(candidate),
                                     (int)strlen(candidate),
                                     EXTENSIONS[cursor]);
    count = impact_resolve_unique_suffix(index, candidate, out_indices, count,
                                         max_out);
  }

  return count;
}

/**
 * 解析 Vue 说明符
 * <p>
 * 三类说明符：
 * 1. `@/` 或 `~/` 别名：按「去掉别名前缀后的唯一相对后缀」解析，
 *    同时兼容仓库根为 src 与 web/src 两种布局，不读取构建配置；
 * 2. 相对路径：与 TS/JS 相同，扩展名候选包含 .vue；
 * 3. 模板组件名（PascalCase）：先按 components
 * 目录后缀匹配，再退回唯一同名后缀。
 * </p>
 *
 * @param index 路径索引
 * @param from_path 依赖方路径
 * @param specifier 说明符
 * @param out_indices 输出下标
 * @param max_out 上限
 * @return 解析数量
 */
int impact_resolve_vue(const ImpactPathIndex *index, const char *from_path,
                       const char *specifier, int *out_indices, int max_out) {
  char joined[IMPACT_PATH_CAPACITY];
  char base[IMPACT_PATH_CAPACITY];
  char components[IMPACT_PATH_CAPACITY];

  if (specifier[0] == '.') {
    impact_resolve_copy_dirname(from_path, base, sizeof(base));
    (void)impact_resolve_join_and_normalize(base, specifier, joined,
                                            sizeof(joined));
    return impact_resolve_script_path(index, joined, out_indices, 0, max_out);
  }

  // 别名：@/ 与 ~/ 统一去掉前缀后按唯一后缀解析
  if ((specifier[0] == '@' || specifier[0] == '~') && specifier[1] == '/') {
    (void)impact_resolve_join_and_normalize("", specifier + 2, joined,
                                            sizeof(joined));
    return resolve_suffix_with_extensions(index, joined, out_indices, 0,
                                          max_out);
  }

  // 模板组件名：优先 components 目录
  components[0] = '\0';
  (void)impact_resolve_append_text(components, sizeof(components), 0,
                                   "components/");
  (void)impact_resolve_append_text(components, sizeof(components),
                                   (int)strlen(components), specifier);
  (void)impact_resolve_append_text(components, sizeof(components),
                                   (int)strlen(components), ".vue");
  const int count = impact_resolve_unique_suffix(index, components,
                                                 out_indices, 0, max_out);
  if (count > 0) {
    return count;
  }

  (void)impact_resolve_join_and_normalize("", specifier, joined,
                                          sizeof(joined));
  return resolve_suffix_with_extensions(index, joined, out_indices, 0, max_out);
}
