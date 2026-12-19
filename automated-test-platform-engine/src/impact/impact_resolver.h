/**
 * @file impact_resolver.h
 * 依赖说明符路径解析
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_RESOLVER_H
#define ATP_ENGINE_IMPACT_RESOLVER_H

#include "impact_internal.h"
#include "impact_path_index.h"

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 把依赖说明符解析为仓库内文件下标
 * <p>
 * 只返回仓库索引中真实存在的文件；无法解析时返回 0，不猜测不存在的文件。
 * </p>
 *
 * @param index 仓库路径索引（必须已排序）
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
                            int *out_indices, int max_out);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_RESOLVER_H */
