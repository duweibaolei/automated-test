/**
 * @file impact_resolve_python.c
 * Python 依赖说明符路径解析
 *
 * @Author ByDWL
 */

#include "impact_resolve_internal.h"

#include <string.h>

/**
 * 拆分前导相对点与模块路径
 *
 * @param specifier 说明符
 * @param raw_length 说明符长度
 * @param module 输出模块路径
 * @param size 输出缓冲区大小
 * @param out_leading_dots 输出前导点数量
 * @return 模块长度
 */
static int python_split_module(const char *specifier, size_t raw_length,
                               char *module, size_t size,
                               int *out_leading_dots) {
  int leading_dots = 0;
  int module_length = 0;

  while (leading_dots < (int)raw_length && specifier[leading_dots] == '.') {
    ++leading_dots;
  }
  module[0] = '\0';
  for (size_t cursor = (size_t)leading_dots; cursor < raw_length; ++cursor) {
    const char value = specifier[cursor] == '.' ? '/' : specifier[cursor];

    if (module_length < (int)size - 1) {
      module[module_length] = value;
      ++module_length;
      module[module_length] = '\0';
    }
  }
  *out_leading_dots = leading_dots;
  return module_length;
}

/**
 * 计算相对导入的基准目录
 *
 * @param from_path 依赖方路径
 * @param leading_dots 前导点数量
 * @param base 输出基准目录
 * @param size 缓冲区大小
 */
static void python_relative_base(const char *from_path, int leading_dots,
                                 char *base, size_t size) {
  base[0] = '\0';
  if (leading_dots <= 0) {
    return;
  }
  impact_resolve_copy_dirname(from_path, base, size);
  for (int ascent = 1; ascent < leading_dots; ++ascent) {
    char *slash = strrchr(base, '/');

    if (slash == NULL) {
      base[0] = '\0';
      break;
    }
    *slash = '\0';
  }
}

/**
 * 尝试以指定后缀精确匹配候选路径
 *
 * @param index 路径索引
 * @param candidate 候选路径
 * @param suffix 追加后缀
 * @param out_indices 输出下标
 * @param count 当前数量
 * @param max_out 上限
 * @return 追加后的数量
 */
static int python_try_exact(const ImpactPathIndex *index, const char *candidate,
                            const char *suffix, int *out_indices, int count,
                            int max_out) {
  char with_extension[IMPACT_PATH_CAPACITY];
  int length;

  with_extension[0] = '\0';
  length = impact_resolve_append_text(with_extension, sizeof(with_extension), 0,
                                      candidate);
  length = impact_resolve_append_text(with_extension, sizeof(with_extension),
                                      length, suffix);
  (void)length;
  return impact_resolve_exact_path(index, with_extension, out_indices, count,
                                   max_out);
}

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
                          const char *specifier, int *out_indices, int max_out) {
  char module[IMPACT_PATH_CAPACITY];
  char base[IMPACT_PATH_CAPACITY];
  char candidate[IMPACT_PATH_CAPACITY];
  int leading_dots = 0;
  int count = 0;
  const size_t raw_length = strlen(specifier);
  const int module_length = python_split_module(specifier, raw_length, module,
                                                sizeof(module), &leading_dots);

  python_relative_base(from_path, leading_dots, base, sizeof(base));
  if (module_length > 0) {
    (void)impact_resolve_join_and_normalize(base, module, candidate,
                                            sizeof(candidate));
    count = python_try_exact(index, candidate, ".py", out_indices, count, max_out);
    count = python_try_exact(index, candidate, "/__init__.py", out_indices,
                             count, max_out);
  }
  // 绝对模块名兜底：仓库根目录
  if (leading_dots == 0 && module_length > 0 && count == 0) {
    (void)impact_resolve_join_and_normalize("", module, candidate, sizeof(candidate));
    count = python_try_exact(index, candidate, ".py", out_indices, count, max_out);
  }
  // 仓库内存在包根目录时按唯一相对后缀兜底
  if (count == 0 && module_length > 0) {
    char relative[IMPACT_PATH_CAPACITY];

    relative[0] = '\0';
    (void)impact_resolve_append_text(relative, sizeof(relative), 0, module);
    (void)impact_resolve_append_text(relative, sizeof(relative),
                                     (int)strlen(relative), ".py");
    count = impact_resolve_unique_suffix(index, relative, out_indices, count, max_out);
  }
  return count;
}
