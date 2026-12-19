/**
 * @file impact_types.h
 * 影响分析模块公共数据结构
 * <p>
 * 内存约定
 * -
 * scope_type、scope_name、scope_path、impact_kind、evidence、related_files、impacts
 *   由被调用方分配，调用方必须使用 impact_result_free 释放。
 * - message 指向静态或线程局部缓冲区，禁止释放。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_TYPES_H
#define ATP_ENGINE_IMPACT_TYPES_H

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 变更文件输入
 */
typedef struct {
  const char *file_path;    /**< 文件路径 */
  const int *added_lines;   /**< 新增行号（新树） */
  int added_line_count;     /**< 新增行号数量 */
  const int *removed_lines; /**< 删除行号（旧树） */
  int removed_line_count;   /**< 删除行号数量 */
} ImpactChangedFile;

/**
 * 范围影响
 */
typedef struct {
  char *scope_type;       /**< 范围类型 */
  char *scope_name;       /**< 范围名称 */
  char *scope_path;       /**< 范围路径 */
  char **related_files;   /**< 关联文件数组 */
  int related_file_count; /**< 关联文件数量 */
  char *impact_kind;      /**< 影响类型 */
  char *evidence;         /**< 影响依据 */
} ScopeImpact;

/**
 * 影响分析结果
 */
typedef struct {
  int code;             /**< 响应码 */
  const char *message;  /**< 响应消息（静态或线程局部） */
  int impact_count;     /**< 影响范围数量 */
  ScopeImpact *impacts; /**< 影响范围数组 */
} ImpactResult;

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_TYPES_H */
