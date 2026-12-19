/**
 * @file health_types.h
 * 健康检查公共数据结构
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_HEALTH_TYPES_H
#define ATP_ENGINE_HEALTH_TYPES_H

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 健康检查结果
 */
typedef struct {
  int healthy;         /**< 是否健康 */
  const char *version; /**< 引擎版本（静态字符串） */
  const char *reason;  /**< 不健康原因（静态字符串，健康时为空串） */
} HealthResult;

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_HEALTH_TYPES_H */
