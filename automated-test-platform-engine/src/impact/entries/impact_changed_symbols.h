/**
 * @file impact_changed_symbols.h
 * 变更行号到符号的归属与符号条目输出接口
 * <p>
 * 只负责行号命中符号的判定、命中数组生命周期与符号条目追加，
 * 不参与文件级条目依据构造与依赖图查询。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_ENTRIES_IMPACT_CHANGED_SYMBOLS_H
#define ATP_ENGINE_IMPACT_ENTRIES_IMPACT_CHANGED_SYMBOLS_H

#include "impact/impact_analysis_internal.h"
#include "types/impact_types.h"

#ifdef __cplusplus
extern "C" {
#endif

/** 变更文件符号命中标记 */
typedef struct ImpactChangedSymbolHits {
    int* hit_line;      /**< 新增行命中行号数组 */
    int* hit_removed;   /**< 删除行命中行号数组 */
    int* hit_degraded;  /**< 降级判定标记数组 */
    int symbol_count;   /**< 数组长度 */
    int attributed;     /**< 成功归属到符号的变更行数量 */
} ImpactChangedSymbolHits;

/**
 * 计算变更行号到符号的归属
 *
 * @param parsed_file 文件解析结果
 * @param change 变更文件输入
 * @param hits 输出命中标记
 * @return 0 成功，-1 内存不足
 */
int impact_changed_symbol_hits_build(const ImpactParsedFile* parsed_file,
                                     const ImpactChangedFile* change,
                                     ImpactChangedSymbolHits* hits);

/**
 * 释放命中标记内部数组
 *
 * @param hits 命中标记
 */
void impact_changed_symbol_hits_release(ImpactChangedSymbolHits* hits);

/**
 * 追加按行号命中的符号条目
 *
 * @param builder 结果构建器
 * @param parsed_file 文件解析结果
 * @param path 文件路径
 * @param scope_type 范围类型
 * @param hits 命中标记
 * @param symbol_total 符号计数
 * @return 0 成功，-1 内存不足
 */
int impact_changed_symbol_hit_entries_append(ImpactResultBuilder* builder,
                                             const ImpactParsedFile* parsed_file,
                                             const char* path,
                                             const char* scope_type,
                                             const ImpactChangedSymbolHits* hits,
                                             int* symbol_total);

/**
 * 追加文件内全部声明符号条目（无行号输入场景）
 *
 * @param builder 结果构建器
 * @param parsed_file 文件解析结果
 * @param path 文件路径
 * @param scope_type 范围类型
 * @param symbol_total 符号计数
 * @return 0 成功，-1 内存不足
 */
int impact_changed_symbol_declared_entries_append(ImpactResultBuilder* builder,
                                                  const ImpactParsedFile* parsed_file,
                                                  const char* path,
                                                  const char* scope_type,
                                                  int* symbol_total);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_ENTRIES_IMPACT_CHANGED_SYMBOLS_H */
