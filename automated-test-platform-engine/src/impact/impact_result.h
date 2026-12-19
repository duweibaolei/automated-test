/**
 * @file impact_result.h
 * 影响分析结果组装
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_RESULT_H
#define ATP_ENGINE_IMPACT_RESULT_H

#include "types/impact_types.h"

#ifdef __cplusplus
extern "C" {
#endif

/** 单条影响关联文件上限 */
#define IMPACT_MAX_RELATED_FILES 50

/** 结果条目总数上限 */
#define IMPACT_MAX_IMPACTS 300

/**
 * 结果构建器
 */
typedef struct {
  ScopeImpact *impacts; /**< 影响数组 */
  int count;            /**< 数量 */
  int capacity;         /**< 容量 */
} ImpactResultBuilder;

/**
 * 初始化构建器
 *
 * @param builder 构建器
 */
void impact_result_builder_init(ImpactResultBuilder *builder);

/**
 * 释放构建器持有的未移交内存
 *
 * @param builder 构建器
 */
void impact_result_builder_release(ImpactResultBuilder *builder);

/**
 * 追加一条影响范围
 *
 * @param builder 构建器
 * @param scope_type 范围类型
 * @param scope_name 范围名称
 * @param scope_path 范围路径
 * @param impact_kind 影响类型（可为 NULL）
 * @param evidence 影响依据（可为 NULL）
 * @param related_files 关联文件数组（可为 NULL）
 * @param related_count 关联文件数量
 * @return 0 成功，-1 内存不足或达到上限
 */
int impact_result_builder_add(ImpactResultBuilder *builder,
                              const char *scope_type, const char *scope_name,
                              const char *scope_path, const char *impact_kind,
                              const char *evidence,
                              const char *const *related_files,
                              int related_count);

/**
 * 把构建结果移交给 ImpactResult
 *
 * @param builder 构建器
 * @param result 输出结果
 */
void impact_result_builder_attach(ImpactResultBuilder *builder,
                                  ImpactResult *result);

/**
 * 按路径推导业务范围类型
 * <p>
 * 规则是确定性的路径约定映射，不读取文件内容；返回值指向静态字符串。
 * </p>
 *
 * @param path 仓库相对路径
 * @return 范围类型编码
 */
const char *impact_scope_type_for_path(const char *path);

/**
 * 取路径最后一段
 *
 * @param path 路径
 * @return 静态缓冲区中的文件名
 */
const char *impact_scope_name_for_path(const char *path);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_RESULT_H */
