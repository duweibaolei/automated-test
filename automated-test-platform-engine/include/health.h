/**
 * @file health.h
 * 健康检查模块接口
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_HEALTH_H
#define ATP_ENGINE_HEALTH_H

#include "types/health_types.h"

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 引擎健康检查
 *
 * @return 健康检查结果
 */
HealthResult engine_health_check(void);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_HEALTH_H */
