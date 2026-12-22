/**
 * @file result_entry.h
 * 结果条目级释放内部接口
 * <p>
 * 供结果组装构建器与公共结果释放函数共用同一份字段释放逻辑，
 * 避免业务模块复制 ScopeImpact 的字段释放代码。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_COMMON_CLEANUP_RESULT_ENTRY_H
#define ATP_ENGINE_COMMON_CLEANUP_RESULT_ENTRY_H

#include "types/impact_types.h"

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 释放单条影响分析条目内部字段
 * <p>
 * 仅释放条目持有的字符串与相关文件数组，不释放条目本身；
 * 对已置空字段幂等。
 * </p>
 *
 * @param entry 条目指针，可为 NULL
 */
void impact_scope_entry_release(ScopeImpact *entry);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_COMMON_CLEANUP_RESULT_ENTRY_H */
