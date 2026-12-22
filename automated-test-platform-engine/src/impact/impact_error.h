/**
 * @file impact_error.h
 * 影响分析错误构造
 * <p>
 * 提供线程局部错误消息缓冲区，保证 ImpactResult.message 可读且无需调用方释放。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_ERROR_H
#define ATP_ENGINE_IMPACT_ERROR_H

#include "types/impact_types.h"


#ifdef __cplusplus
extern "C" {
#endif

/**
 * 格式化错误消息到线程局部缓冲区
 *
 * @param format 格式串
 * @return 缓冲区指针
 */
const char* impact_set_error(const char* format, ...);

/**
 * 构造错误结果
 *
 * @param code 错误码
 * @param message 消息
 * @return 影响分析结果
 */
ImpactResult impact_make_error(int code, const char* message);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_ERROR_H */
