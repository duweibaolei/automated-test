/**
 * @file impact_impacted_entries.c
 * 受影响文件条目与依赖证据组装
 *
 * @Author ByDWL
 */

#include "impact_analysis_internal.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <stdio.h>
#include <string.h>

#include "impact_language.h"
#include "impact_resolver.h"

/** 受影响文件条目关联文件上限 */
#define IMPACT_MAX_DIRECT_PER_IMPACTED 20

/** 影响类型编码 */
#define IMPACT_KIND_DIRECT_DEPENDENT "direct_dependent"
#define IMPACT_KIND_TRANSITIVE_DEPENDENT "transitive_dependent"

/**
 * 判断目标是否比当前文件更靠近变更文件
 *
 * @param target 目标文件下标
 * @param seeds 变更文件下标
 * @param seed_count 变更文件数量
 * @param hits 闭包命中
 * @param hit_count 命中数量
 * @param depth 当前文件深度
 * @return 更近返回 1
 */
static int is_closer_target(int target, const int* seeds, int seed_count,
                            const DependencyGraphHit* hits, int hit_count, int depth) {
    int index;

    if (depth <= 1) {
        for (index = 0; index < seed_count; ++index) {
            if (seeds[index] == target) {
                return 1;
            }
        }
        return 0;
    }

    for (index = 0; index < hit_count; ++index) {
        if (hits[index].depth == depth - 1 && hits[index].file_index == target) {
            return 1;
        }
    }

    return 0;
}

/**
 * 为受影响文件构造依赖依据
 *
 * @param combined 路径索引
 * @param parsed 解析结果数组
 * @param file_index 受影响文件下标
 * @param seeds 变更文件下标
 * @param seed_count 变更文件数量
 * @param hits 闭包命中
 * @param hit_count 命中数量
 * @param depth 当前文件深度
 * @param out 证据缓冲区
 * @param capacity 容量
 */
static void build_dependent_evidence(const ImpactPathIndex* combined,
                                     const ImpactParsedFile* parsed, int file_index,
                                     const int* seeds, int seed_count,
                                     const DependencyGraphHit* hits, int hit_count, int depth,
                                     char* out, size_t capacity) {
    const char* path = impact_path_index_get(combined, file_index);
    int dependency_index;

    (void)snprintf(out, capacity, "%s 距变更文件的依赖深度为 %d",
                   path != NULL ? path : "", depth);

    for (dependency_index = 0; dependency_index < parsed[file_index].dependency_count;
         ++dependency_index) {
        const ImpactDependency* dependency = &parsed[file_index].dependencies[dependency_index];
        int targets[IMPACT_MAX_RESOLVED_TARGETS];
        int target_count;
        int target_index;

        target_count = impact_resolver_resolve(combined, impact_language_of_path(path), path,
                                               dependency->specifier,
                                               (int)strlen(dependency->specifier), targets,
                                               IMPACT_MAX_RESOLVED_TARGETS);
        for (target_index = 0; target_index < target_count; ++target_index) {
            if (!is_closer_target(targets[target_index], seeds, seed_count, hits, hit_count,
                                  depth)) {
                continue;
            }
            (void)snprintf(out, capacity, "%s:%d %s %s", path != NULL ? path : "",
                           dependency->line, impact_dependency_verb(dependency->kind),
                           dependency->specifier);
            return;
        }
    }
}

/**
 * 追加受影响文件条目
 *
 * @param builder 结果构建器
 * @param graph 依赖图
 * @param combined 路径索引
 * @param hits 闭包命中
 * @param hit_count 命中数量
 * @param is_changed 变更文件标记
 * @return 0 成功，-1 内存不足
 */
int impact_append_impacted_entries(ImpactResultBuilder* builder, const DependencyGraph* graph,
                                   const ImpactPathIndex* combined,
                                   const ImpactParsedFile* parsed,
                                   const DependencyGraphHit* hits, int hit_count,
                                   const int* is_changed, const int* seeds, int seed_count,
                                   int* emitted_count) {
    int cursor;

    for (cursor = 0; cursor < hit_count; ++cursor) {
        const int file_index = hits[cursor].file_index;
        const char* path;
        const char* scope_type;
        const char* scope_name;
        const int* dependents = NULL;
        int dependent_count = 0;
        const char* related[IMPACT_MAX_DIRECT_PER_IMPACTED];
        int related_count = 0;
        int related_cursor;
        const char* impact_kind;
        char evidence[IMPACT_EVIDENCE_BUFFER];

        if (is_changed[file_index]) {
            continue;
        }

        path = impact_path_index_get(combined, file_index);
        scope_type = impact_scope_type_for_path(path);
        scope_name = impact_scope_name_for_path(path);
        impact_kind = hits[cursor].depth <= 1 ? IMPACT_KIND_DIRECT_DEPENDENT
                                              : IMPACT_KIND_TRANSITIVE_DEPENDENT;
        build_dependent_evidence(combined, parsed, file_index, seeds, seed_count, hits, hit_count,
                                 hits[cursor].depth, evidence, sizeof(evidence));

        dependents = dependency_graph_direct_dependents(graph, file_index, &dependent_count);
        for (related_cursor = 0;
             related_cursor < dependent_count && related_count < IMPACT_MAX_DIRECT_PER_IMPACTED;
             ++related_cursor) {
            const char* related_path = impact_path_index_get(combined,
                                                             dependents[related_cursor]);

            if (related_path != NULL) {
                related[related_count] = related_path;
                ++related_count;
            }
        }

        if (impact_result_builder_add(builder, scope_type, scope_name, path, impact_kind,
                                      evidence, related, related_count) != 0) {
            return -1;
        }
        *emitted_count = *emitted_count + 1;
    }

    return 0;
}

#endif /* ATP_HAVE_LIBGIT2 */
