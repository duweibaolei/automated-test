/**
 * @file impact_resolve_python.c
 * Python 依赖说明符路径解析
 *
 * @Author ByDWL
 */

#include "impact_resolve_internal.h"

#include <string.h>

/**
 * 解析 Python 说明符
 *
 * @param index 路径索引
 * @param from_path 依赖方路径
 * @param specifier 说明符
 * @param out_indices 输出下标
 * @param max_out 上限
 * @return 解析数量
 */
int impact_resolve_python(const ImpactPathIndex *index, const char *from_path,
                          const char *specifier, int *out_indices,
                          int max_out) {
  char module[IMPACT_PATH_CAPACITY];
  char base[IMPACT_PATH_CAPACITY];
  char candidate[IMPACT_PATH_CAPACITY];
  int leading_dots = 0;
  int count = 0;
  int module_length = 0;
  const size_t raw_length = strlen(specifier);

  while (leading_dots < (int)raw_length && specifier[leading_dots] == '.') {
    ++leading_dots;
  }

  module[0] = '\0';
  for (size_t cursor = (size_t)leading_dots; cursor < raw_length; ++cursor) {
    const char value = specifier[cursor] == '.' ? '/' : specifier[cursor];

    if (module_length < (int)sizeof(module) - 1) {
      module[module_length] = value;
      ++module_length;
      module[module_length] = '\0';
    }
  }

  if (leading_dots > 0) {
    impact_resolve_copy_dirname(from_path, base, sizeof(base));
    for (int ascent = 1; ascent < leading_dots; ++ascent) {
      char *slash = strrchr(base, '/');

      if (slash == NULL) {
        base[0] = '\0';
        break;
      }
      *slash = '\0';
    }
  } else {
    base[0] = '\0';
  }

  if (module_length > 0) {
    (void)impact_resolve_join_and_normalize(base, module, candidate,
                                            sizeof(candidate));
    {
      char with_extension[IMPACT_PATH_CAPACITY];

      with_extension[0] = '\0';
      (void)impact_resolve_append_text(with_extension, sizeof(with_extension),
                                       0, candidate);
      (void)impact_resolve_append_text(with_extension, sizeof(with_extension),
                                       (int)strlen(with_extension), ".py");
      count = impact_resolve_exact_path(index, with_extension, out_indices,
                                        count, max_out);

      with_extension[0] = '\0';
      (void)impact_resolve_append_text(with_extension, sizeof(with_extension),
                                       0, candidate);
      (void)impact_resolve_append_text(with_extension, sizeof(with_extension),
                                       (int)strlen(with_extension),
                                       "/__init__.py");
      count = impact_resolve_exact_path(index, with_extension, out_indices,
                                        count, max_out);
    }
  }

  // 绝对模块名兜底：仓库根目录
  if (leading_dots == 0 && module_length > 0 && count == 0) {
    (void)impact_resolve_join_and_normalize("", module, candidate,
                                            sizeof(candidate));
    {
      char with_extension[IMPACT_PATH_CAPACITY];

      with_extension[0] = '\0';
      (void)impact_resolve_append_text(with_extension, sizeof(with_extension),
                                       0, candidate);
      (void)impact_resolve_append_text(with_extension, sizeof(with_extension),
                                       (int)strlen(with_extension), ".py");
      count = impact_resolve_exact_path(index, with_extension, out_indices,
                                        count, max_out);
    }
  }

  // 仓库内存在包根目录时按唯一相对后缀兜底
  if (count == 0 && module_length > 0) {
    char relative[IMPACT_PATH_CAPACITY];

    relative[0] = '\0';
    (void)impact_resolve_append_text(relative, sizeof(relative), 0, module);
    (void)impact_resolve_append_text(relative, sizeof(relative),
                                     (int)strlen(relative), ".py");
    count = impact_resolve_unique_suffix(index, relative, out_indices, count,
                                         max_out);
  }

  return count;
}
