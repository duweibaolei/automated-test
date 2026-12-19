/**
 * @file impact_resolve_internal.h
 * 依赖说明符解析内部接口
 * <p>
 * 仅供路径解析实现与各语言解析规则使用，不对外暴露。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_RESOLVE_INTERNAL_H
#define ATP_ENGINE_IMPACT_RESOLVE_INTERNAL_H

#include "impact_internal.h"
#include "impact_path_index.h"

#ifdef __cplusplus
extern "C" {
#endif

/** 复制路径的目录部分 */
void impact_resolve_copy_dirname(const char *path, char *buffer, size_t capacity);

/** 取路径最后一段 */
const char *impact_resolve_path_basename(const char *path);

/** 追加文本并返回当前长度 */
int impact_resolve_append_text(char *buffer, size_t capacity, int length,
                               const char *text);

/** 拼接并规范化相对路径 */
int impact_resolve_join_and_normalize(const char *base, const char *relative,
                                      char *out, size_t capacity);

/** 追加上限内的唯一下标 */
int impact_resolve_add_unique_index(int *indices, int count, int max_count,
                                    int value);

/** 按唯一相对后缀解析 */
int impact_resolve_unique_suffix(const ImpactPathIndex *index,
                                 const char *relative, int *out_indices,
                                 int count, int max_out);

/** 尝试一个精确路径 */
int impact_resolve_exact_path(const ImpactPathIndex *index, const char *path,
                              int *out_indices, int count, int max_out);

/** 按 TS/JS 扩展名候选尝试路径，Vue 相对路径复用 */
int impact_resolve_script_path(const ImpactPathIndex *index,
                               const char *base_path, int *out_indices,
                               int count, int max_out);

/** 解析 Java 说明符 */
int impact_resolve_java(const ImpactPathIndex *index, const char *specifier,
                        int *out_indices, int max_out);

/** 解析 Python 说明符 */
int impact_resolve_python(const ImpactPathIndex *index, const char *from_path,
                          const char *specifier, int *out_indices,
                          int max_out);

/** 解析 TS/JS 说明符 */
int impact_resolve_script(const ImpactPathIndex *index, const char *from_path,
                          const char *specifier, int *out_indices, int max_out);

/** 解析 Vue 说明符 */
int impact_resolve_vue(const ImpactPathIndex *index, const char *from_path,
                       const char *specifier, int *out_indices, int max_out);

/** 解析 C/C++ 说明符 */
int impact_resolve_c(const ImpactPathIndex *index, const char *from_path,
                     const char *specifier, int *out_indices, int max_out);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_RESOLVE_INTERNAL_H */
