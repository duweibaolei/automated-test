/**
 * @file impact_resolver.c
 * 依赖说明符路径解析实现
 * <p>
 * 只做确定性的路径拼接与仓库索引查找，不读取文件内容。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_resolver.h"
#include "impact_resolve_internal.h"

#include <string.h>

/**
 * 把依赖说明符解析为仓库内文件下标
 *
 * @param index 仓库路径索引
 * @param language 依赖方语言
 * @param from_path 依赖方路径
 * @param specifier 说明符
 * @param specifier_length 说明符长度
 * @param out_indices 输出下标数组
 * @param max_out 输出上限
 * @return 解析到的数量（>=0）
 */
int impact_resolver_resolve(const ImpactPathIndex *index,
                            ImpactLanguage language, const char *from_path,
                            const char *specifier, int specifier_length,
                            int *out_indices, int max_out) {
  char buffer[IMPACT_PATH_CAPACITY];

  if (index == NULL || from_path == NULL || specifier == NULL ||
      out_indices == NULL || max_out <= 0 || specifier_length <= 0) {
    return 0;
  }

  int length = specifier_length;
  if (length > (int)sizeof(buffer) - 1) {
    length = (int)sizeof(buffer) - 1;
  }
  memcpy(buffer, specifier, (size_t)length);
  buffer[length] = '\0';

  switch (language) {
  case IMPACT_LANGUAGE_JAVA:
    return impact_resolve_java(index, buffer, out_indices, max_out);
  case IMPACT_LANGUAGE_PYTHON:
    return impact_resolve_python(index, from_path, buffer, out_indices, max_out);
  case IMPACT_LANGUAGE_TYPESCRIPT:
  case IMPACT_LANGUAGE_JAVASCRIPT:
    return impact_resolve_script(index, from_path, buffer, out_indices, max_out);
  case IMPACT_LANGUAGE_VUE:
    return impact_resolve_vue(index, from_path, buffer, out_indices, max_out);
  case IMPACT_LANGUAGE_C:
  case IMPACT_LANGUAGE_CPP:
    return impact_resolve_c(index, from_path, buffer, out_indices, max_out);
  default:
    return 0;
  }
}
