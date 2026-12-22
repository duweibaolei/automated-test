/**
 * @file impact_changed_entries.c
 * 变更文件条目组装
 * <p>
 * 只负责文件级依据、关联文件与入口编排；符号归属与符号条目输出位于
 * entries/impact_changed_symbols 子模块。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_analysis_internal.h"
#include "impact_constants.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <stdio.h>
#include <string.h>

#include "impact/entries/impact_changed_symbols.h"
#include "impact_language.h"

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
 * 写入变更文件依据并附带锚点回退说明
 *
 * @param evidence 输出缓冲区
 * @param size 缓冲区大小
 * @param path 文件路径
 * @param end_commit 请求的结束提交
 * @param anchor_fallback 锚点是否回退
 * @param resolved_revision 实际解析到的修订
 */
static void format_changed_evidence(char* evidence, size_t size, const char* path,
                                    const char* end_commit, int anchor_fallback,
                                    const char* resolved_revision) {
    size_t used;

    (void)snprintf(evidence, size, "变更文件：%s", path);
    if (!anchor_fallback) {
        return;
    }
    used = strlen(evidence);
    (void)snprintf(evidence + used, size - used,
                   " [锚点回退：未找到结束提交 %s，已解析 %s]",
                   (end_commit != NULL && end_commit[0] != '\0') ? end_commit : "?",
                   (resolved_revision != NULL && resolved_revision[0] != '\0')
                       ? resolved_revision
                       : ATP_GIT_REF_HEAD);
}

/**
 * 收集与变更文件直接关联的上游依赖路径
 *
 * @param graph 依赖图
 * @param combined 路径索引
 * @param seed 变更文件下标
 * @param related 输出关联路径数组
 * @return 关联路径数量
 */
static int collect_related_files(const DependencyGraph* graph,
                                 const ImpactPathIndex* combined, int seed,
                                 const char** related) {
    const int* dependents = NULL;
    int dependent_count = 0;
    int related_count = 0;
    int cursor;

    dependents = dependency_graph_direct_dependents(graph, seed, &dependent_count);
    for (cursor = 0; cursor < dependent_count &&
                     related_count < IMPACT_MAX_DIRECT_PER_CHANGED;
         ++cursor) {
        const char* related_path = impact_path_index_get(combined, dependents[cursor]);

        if (related_path != NULL) {
            related[related_count] = related_path;
            ++related_count;
        }
    }
    return related_count;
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
    const char* related[IMPACT_MAX_DIRECT_PER_CHANGED];
    const int related_count = collect_related_files(graph, combined, seed, related);
    const ImpactParsedFile* parsed_file = &parsed[seed];
    const int has_lines = change != NULL && (change->added_line_count > 0 ||
                                            change->removed_line_count > 0);
    char evidence[IMPACT_EVIDENCE_BUFFER];

    format_changed_evidence(evidence, sizeof(evidence), path, end_commit,
                            anchor_fallback, resolved_revision);
    if (!has_lines) {
        if (impact_result_builder_add(builder, scope_type, scope_name, path,
                                      IMPACT_KIND_CHANGED_FILE, evidence, related,
                                      related_count) != 0) {
            return -1;
        }
        return impact_changed_symbol_declared_entries_append(
            builder, parsed_file, path, scope_type, symbol_total);
    }

    {
        ImpactChangedSymbolHits hits;

        if (impact_changed_symbol_hits_build(parsed_file, change, &hits) != 0) {
            return -1;
        }
        if (hits.attributed == 0) {
            const size_t used = strlen(evidence);
            const char* suffix = impact_language_of_path(path) == IMPACT_LANGUAGE_VUE
                                     ? "模板或非脚本变更，未归属到 JS 符号"
                                     : "变更行位于已声明符号之外";

            (void)snprintf(evidence + used, sizeof(evidence) - used, "；%s", suffix);
        }
        if (impact_result_builder_add(builder, scope_type, scope_name, path,
                                      IMPACT_KIND_CHANGED_FILE, evidence, related,
                                      related_count) != 0 ||
            impact_changed_symbol_hit_entries_append(builder, parsed_file, path,
                                                     scope_type, &hits,
                                                     symbol_total) != 0) {
            impact_changed_symbol_hits_release(&hits);
            return -1;
        }
        impact_changed_symbol_hits_release(&hits);
    }
    return 0;
}

#endif /* ATP_HAVE_LIBGIT2 */
