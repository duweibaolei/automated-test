/**
 * @file impact_changed_entries.c
 * 变更文件与符号影响条目组装
 *
 * @Author ByDWL
 */

#include "impact_analysis_internal.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "impact_language.h"

/** 单个变更文件输出的符号上限 */
#define IMPACT_MAX_SYMBOLS_PER_FILE 30

/** 变更文件条目关联文件上限 */
#define IMPACT_MAX_DIRECT_PER_CHANGED 50

/** 影响类型编码 */
#define IMPACT_KIND_SYMBOL "symbol"
#define IMPACT_KIND_CHANGED_SYMBOL "changed_symbol"
#define IMPACT_KIND_CHANGED_FILE "changed_file"

/**
 * 依赖种类对应的可读动词
 *
 * @param kind 依赖种类
 * @return 静态字符串
 */
const char* impact_dependency_verb(ImpactDependencyKind kind) {
    switch (kind) {
        case IMPACT_DEPENDENCY_INCLUDE:
            return "引入";
        case IMPACT_DEPENDENCY_REQUIRE:
            return "引用";
        case IMPACT_DEPENDENCY_EXPORT_FROM:
            return "转导出";
        case IMPACT_DEPENDENCY_COMPONENT:
            return "使用组件";
        case IMPACT_DEPENDENCY_IMPORT:
        default:
            return "导入";
    }
}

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
 * @param parsed 解析结果
 * @param file_index 文件下标
 * @param line 行号
 * @param out_exact 是否精确包含
 * @return 符号下标，找不到返回 -1
 */
static int symbol_for_line(const ImpactParsedFile* parsed, int file_index, int line,
                           int* out_exact) {
    const ImpactParsedFile* file = &parsed[file_index];
    int best = -1;
    int best_span = 0;
    int index;

    if (out_exact != NULL) {
        *out_exact = 1;
    }

    for (index = 0; index < file->symbol_count && index < IMPACT_MAX_SYMBOLS_PER_FILE; ++index) {
        const ImpactSymbol* symbol = &file->symbols[index];

        if (symbol->line <= line && line <= symbol->end_line) {
            const int span = symbol->end_line - symbol->line;

            if (best < 0 || span < best_span) {
                best = index;
                best_span = span;
            }
        }
    }
    if (best >= 0) {
        return best;
    }

    for (index = 0; index < file->symbol_count && index < IMPACT_MAX_SYMBOLS_PER_FILE; ++index) {
        const ImpactSymbol* symbol = &file->symbols[index];

        if (symbol->line <= line && (best < 0 || symbol->line > file->symbols[best].line)) {
            best = index;
        }
    }
    if (best >= 0 && out_exact != NULL) {
        *out_exact = 0;
    }

    return best;
}

/**
 * 追加变更文件条目及符号条目
 *
 * @param builder 结果构建器
 * @param graph 依赖图
 * @param combined 路径索引
 * @param parsed 解析结果数组
 * @param seed 变更文件下标
 * @param change 变更文件行号输入
 * @param end_commit 请求的结束提交
 * @param anchor_fallback 锚点是否回退
 * @param resolved_revision 实际解析到的修订
 * @param symbol_total 符号计数
 * @return 0 成功，-1 内存不足
 */
int impact_append_changed_entries(ImpactResultBuilder* builder, const DependencyGraph* graph,
                                  const ImpactPathIndex* combined,
                                  const ImpactParsedFile* parsed, int seed,
                                  const ImpactChangedFile* change, const char* end_commit,
                                  int anchor_fallback, const char* resolved_revision,
                                  int* symbol_total) {
    const char* path = impact_path_index_get(combined, seed);
    const char* scope_type = impact_scope_type_for_path(path);
    const char* scope_name = impact_scope_name_for_path(path);
    const int* dependents = NULL;
    int dependent_count = 0;
    const char* related[IMPACT_MAX_DIRECT_PER_CHANGED];
    int related_count = 0;
    int cursor;
    const int has_lines = change != NULL && (change->added_line_count > 0 ||
                                            change->removed_line_count > 0);
    char evidence[IMPACT_EVIDENCE_BUFFER];

    dependents = dependency_graph_direct_dependents(graph, seed, &dependent_count);
    for (cursor = 0; cursor < dependent_count && related_count < IMPACT_MAX_DIRECT_PER_CHANGED;
         ++cursor) {
        const char* related_path = impact_path_index_get(combined, dependents[cursor]);

        if (related_path != NULL) {
            related[related_count] = related_path;
            ++related_count;
        }
    }

    if (!has_lines) {
        (void)snprintf(evidence, sizeof(evidence), "变更文件：%s", path);
        if (anchor_fallback) {
            const size_t used = strlen(evidence);

            (void)snprintf(evidence + used, sizeof(evidence) - used,
                           " [锚点回退：未找到结束提交 %s，已解析 %s]",
                           (end_commit != NULL && end_commit[0] != '\0') ? end_commit : "?",
                           (resolved_revision != NULL && resolved_revision[0] != '\0')
                               ? resolved_revision
                               : "HEAD");
        }
        if (impact_result_builder_add(builder, scope_type, scope_name, path,
                                      IMPACT_KIND_CHANGED_FILE, evidence, related,
                                      related_count) != 0) {
            return -1;
        }

        // 无行号输入时保留旧行为：输出全部声明符号供追溯
        for (cursor = 0; cursor < parsed[seed].symbol_count &&
                         cursor < IMPACT_MAX_SYMBOLS_PER_FILE;
             ++cursor) {
            const ImpactSymbol* symbol = &parsed[seed].symbols[cursor];
            char symbol_path[IMPACT_PATH_CAPACITY];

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

    {
        const int symbol_count = parsed[seed].symbol_count;
        int* hit_line = NULL;
        int* hit_removed = NULL;
        int* hit_degraded = NULL;
        int attributed = 0;
        int index;

        if (symbol_count > 0) {
            hit_line = (int*)calloc((size_t)symbol_count, sizeof(int));
            hit_removed = (int*)calloc((size_t)symbol_count, sizeof(int));
            hit_degraded = (int*)calloc((size_t)symbol_count, sizeof(int));
            if (hit_line == NULL || hit_removed == NULL || hit_degraded == NULL) {
                free(hit_line);
                free(hit_removed);
                free(hit_degraded);
                return -1;
            }
        }

        for (index = 0; index < change->added_line_count; ++index) {
            int exact = 0;
            const int symbol = symbol_for_line(parsed, seed, change->added_lines[index], &exact);

            if (symbol < 0) {
                continue;
            }
            if (hit_line[symbol] == 0) {
                hit_line[symbol] = change->added_lines[index];
            }
            if (!exact) {
                hit_degraded[symbol] = 1;
            }
            ++attributed;
        }

        // 删除行是旧树行号，禁止直接用于新树；这里按位置降级到「所在符号」
        for (index = 0; index < change->removed_line_count; ++index) {
            int exact = 0;
            const int symbol = symbol_for_line(parsed, seed, change->removed_lines[index], &exact);

            (void)exact;
            if (symbol < 0) {
                continue;
            }
            if (hit_line[symbol] == 0 && hit_removed[symbol] == 0) {
                hit_removed[symbol] = change->removed_lines[index];
            }
            hit_degraded[symbol] = 1;
            ++attributed;
        }

        // 文件级依据：锚点回退与无符号命中都在这里如实说明
        (void)snprintf(evidence, sizeof(evidence), "变更文件：%s", path);
        if (anchor_fallback) {
            const size_t used = strlen(evidence);

            (void)snprintf(evidence + used, sizeof(evidence) - used,
                           " [锚点回退：未找到结束提交 %s，已解析 %s]",
                           (end_commit != NULL && end_commit[0] != '\0') ? end_commit : "?",
                           (resolved_revision != NULL && resolved_revision[0] != '\0')
                               ? resolved_revision
                               : "HEAD");
        }
        if (attributed == 0) {
            const size_t used = strlen(evidence);
            const char* suffix = impact_language_of_path(path) == IMPACT_LANGUAGE_VUE
                                     ? "模板或非脚本变更，未归属到 JS 符号"
                                     : "变更行位于已声明符号之外";

            (void)snprintf(evidence + used, sizeof(evidence) - used, "；%s", suffix);
        }

        if (impact_result_builder_add(builder, scope_type, scope_name, path,
                                      IMPACT_KIND_CHANGED_FILE, evidence, related,
                                      related_count) != 0) {
            free(hit_line);
            free(hit_removed);
            free(hit_degraded);
            return -1;
        }

        for (index = 0; index < symbol_count && index < IMPACT_MAX_SYMBOLS_PER_FILE; ++index) {
            const ImpactSymbol* symbol = &parsed[seed].symbols[index];
            char symbol_path[IMPACT_PATH_CAPACITY];

            if (hit_line[index] == 0 && hit_removed[index] == 0) {
                continue;
            }

            (void)snprintf(symbol_path, sizeof(symbol_path), "%s#%s", path, symbol->name);
            if (hit_line[index] != 0 && !hit_degraded[index]) {
                (void)snprintf(evidence, sizeof(evidence),
                               "%s:%d-%d 已变更（新增行 %d）", path, symbol->line,
                               symbol->end_line, hit_line[index]);
            } else if (hit_line[index] != 0) {
                (void)snprintf(evidence, sizeof(evidence),
                               "%s:%d-%d 已变更（新增行 %d；按行号位置降级判定）",
                               path, symbol->line, symbol->end_line, hit_line[index]);
            } else {
                (void)snprintf(evidence, sizeof(evidence),
                               "%s:%d-%d 由删除行 %d 映射（旧树行号；按行号位置"
                               "降级判定）",
                               path, symbol->line, symbol->end_line, hit_removed[index]);
            }

            if (impact_result_builder_add(builder, scope_type, symbol->name, symbol_path,
                                          IMPACT_KIND_CHANGED_SYMBOL, evidence, NULL, 0) != 0) {
                free(hit_line);
                free(hit_removed);
                free(hit_degraded);
                return -1;
            }
            *symbol_total = *symbol_total + 1;
        }

        free(hit_line);
        free(hit_removed);
        free(hit_degraded);
    }

    return 0;
}

#endif /* ATP_HAVE_LIBGIT2 */
