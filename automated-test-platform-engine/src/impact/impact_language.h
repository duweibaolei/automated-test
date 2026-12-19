/**
 * @file impact_language.h
 * 影响分析语言识别
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_LANGUAGE_H
#define ATP_ENGINE_IMPACT_LANGUAGE_H

#include "impact_internal.h"

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 按文件路径识别语言
 *
 * @param path 仓库相对路径
 * @return 语言枚举，不支持时返回 IMPACT_LANGUAGE_UNKNOWN
 */
ImpactLanguage impact_language_of_path(const char* path);

/**
 * 判断扩展名是否属于支持的语言
 *
 * @param path 仓库相对路径
 * @return 支持返回 1，否则 0
 */
int impact_language_is_supported(const char* path);

/**
 * 支持语言的扩展名说明（静态字符串）
 *
 * @return 扩展名列表
 */
const char* impact_language_supported_extensions(void);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_LANGUAGE_H */
