/**
 * @file impact_changed_symbols.c
 * 变更行号到符号的归属与符号条目输出实现
 *
 * @Author ByDWL
 */

#include "impact/entries/impact_changed_symbols.h"

#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "impact/impact_constants.h"
#include "impact/impact_result.h"

/**
 * 符号种类对应的可读名词
 *
 * @param kind 符号种类
 * @return 静态字符串
 */
static const char* symbol_noun(ImpactSymbolKind kind) {
    switch (kind) {
        case IMPACT_SYMBOL_TYPE:
            return "类型";
        case IMPACT_SYMBOL_FUNCTION:
            return "函数";
        case IMPACT_SYMBOL_METHOD:
        default:
            return "方法";
    }
}

/**
 * 查找行号所属符号
 * <p>
 * 优先返回包含该行的最小符号体（方法优先于外层类）；若没有符号包含该行，
 * 退化为「该行之前最近的声明」，并通过 out_exact 标记为降级判定。
 * </p>
 *
 * @param parsed_file 文件解析结果
 * @param line 行号
 * @param out_exact 是否精确包含
 * @return 符号下标，找不到返回 -1
 */
static int symbol_for_line(const ImpactParsedFile* parsed_file, int line,
                           int* out_exact) {
    const ImpactSymbol* symbols = parsed_file->symbols;
    const int limit = parsed_file->symbol_count < IMPACT_MAX_SYMBOLS_PER_FILE
                          ? parsed_file->symbol_count
                          : IMPACT_MAX_SYMBOLS_PER_FILE;
    int best = -1;
    int best_span = 0;
    int index;

    if (out_exact != NULL) {
        *out_exact = 1;
    }
    for (index = 0; index < limit; ++index) {
        if (symbols[index].line <= line && line <= symbols[index].end_line) {
            const int span = symbols[index].end_line - symbols[index].line;

            if (best < 0 || span < best_span) {
                best = index;
                best_span = span;
            }
        }
    }
    if (best >= 0) {
        return best;
    }
    for (index = 0; index < limit; ++index) {
        if (symbols[index].line <= line &&
            (best < 0 || symbols[index].line > symbols[best].line)) {
            best = index;
        }
    }
    if (best >= 0 && out_exact != NULL) {
        *out_exact = 0;
    }
    return best;
}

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
                                     ImpactChangedSymbolHits* hits) {
    int index;

    memset(hits, 0, sizeof(*hits));
    hits->symbol_count = parsed_file->symbol_count;
    if (hits->symbol_count <= 0) {
        return 0;
    }
    hits->hit_line = (int*)calloc((size_t)hits->symbol_count, sizeof(int));
    hits->hit_removed = (int*)calloc((size_t)hits->symbol_count, sizeof(int));
    hits->hit_degraded = (int*)calloc((size_t)hits->symbol_count, sizeof(int));
    if (hits->hit_line == NULL || hits->hit_removed == NULL ||
        hits->hit_degraded == NULL) {
        impact_changed_symbol_hits_release(hits);
        return -1;
    }
    for (index = 0; index < change->added_line_count; ++index) {
        int exact = 0;
        const int symbol = symbol_for_line(parsed_file, change->added_lines[index], &exact);

        if (symbol < 0) {
            continue;
        }
        if (hits->hit_line[symbol] == 0) {
            hits->hit_line[symbol] = change->added_lines[index];
        }
        if (!exact) {
            hits->hit_degraded[symbol] = 1;
        }
        ++hits->attributed;
    }
    // 删除行是旧树行号，禁止直接用于新树；按位置降级到「所在符号」
    for (index = 0; index < change->removed_line_count; ++index) {
        int exact = 0;
        const int symbol = symbol_for_line(parsed_file, change->removed_lines[index], &exact);

        (void)exact;
        if (symbol < 0) {
            continue;
        }
        if (hits->hit_line[symbol] == 0 && hits->hit_removed[symbol] == 0) {
            hits->hit_removed[symbol] = change->removed_lines[index];
        }
        hits->hit_degraded[symbol] = 1;
        ++hits->attributed;
    }
    return 0;
}

/**
 * 释放命中标记内部数组
 *
 * @param hits 命中标记
 */
void impact_changed_symbol_hits_release(ImpactChangedSymbolHits* hits) {
    if (hits == NULL) {
        return;
    }
    free(hits->hit_line);
    free(hits->hit_removed);
    free(hits->hit_degraded);
    memset(hits, 0, sizeof(*hits));
}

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
                                             int* symbol_total) {
    const int limit = parsed_file->symbol_count < IMPACT_MAX_SYMBOLS_PER_FILE
                          ? parsed_file->symbol_count
                          : IMPACT_MAX_SYMBOLS_PER_FILE;
    int index;

    for (index = 0; index < limit; ++index) {
        const ImpactSymbol* symbol = &parsed_file->symbols[index];
        char symbol_path[IMPACT_PATH_CAPACITY];
        char evidence[IMPACT_EVIDENCE_BUFFER];

        if (hits->hit_line[index] == 0 && hits->hit_removed[index] == 0) {
            continue;
        }
        (void)snprintf(symbol_path, sizeof(symbol_path), "%s#%s", path, symbol->name);
        if (hits->hit_line[index] != 0 && !hits->hit_degraded[index]) {
            (void)snprintf(evidence, sizeof(evidence),
                           "%s:%d-%d 已变更（新增行 %d）", path, symbol->line,
                           symbol->end_line, hits->hit_line[index]);
        } else if (hits->hit_line[index] != 0) {
            (void)snprintf(evidence, sizeof(evidence),
                           "%s:%d-%d 已变更（新增行 %d；按行号位置降级判定）",
                           path, symbol->line, symbol->end_line, hits->hit_line[index]);
        } else {
            (void)snprintf(evidence, sizeof(evidence),
                           "%s:%d-%d 由删除行 %d 映射（旧树行号；按行号位置降级判定）",
                           path, symbol->line, symbol->end_line, hits->hit_removed[index]);
        }
        if (impact_result_builder_add(builder, scope_type, symbol->name, symbol_path,
                                      IMPACT_KIND_CHANGED_SYMBOL, evidence, NULL, 0) != 0) {
            return -1;
        }
        *symbol_total = *symbol_total + 1;
    }
    return 0;
}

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
                                                  int* symbol_total) {
    const int limit = parsed_file->symbol_count < IMPACT_MAX_SYMBOLS_PER_FILE
                          ? parsed_file->symbol_count
                          : IMPACT_MAX_SYMBOLS_PER_FILE;
    int cursor;

    // 无行号输入时保留旧行为：输出全部声明符号供追溯
    for (cursor = 0; cursor < limit; ++cursor) {
        const ImpactSymbol* symbol = &parsed_file->symbols[cursor];
        char symbol_path[IMPACT_PATH_CAPACITY];
        char evidence[IMPACT_EVIDENCE_BUFFER];

        (void)snprintf(symbol_path, sizeof(symbol_path), "%s#%s", path, symbol->name);
        (void)snprintf(evidence, sizeof(evidence), "%s:%d 声明了%s %s", path,
                       symbol->line, symbol_noun(symbol->kind), symbol->name);
        if (impact_result_builder_add(builder, scope_type, symbol->name, symbol_path,
                                      IMPACT_KIND_SYMBOL, evidence, NULL, 0) != 0) {
            return -1;
        }
        *symbol_total = *symbol_total + 1;
    }
    return 0;
}
