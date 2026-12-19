/**
 * @file impact_analysis_graph.c
 * 影响分析仓库文件解析与依赖图构建
 * <p>
 * 负责读取真实仓库中的受支持源码、生成解析结果，并把依赖说明符解析为图边。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_analysis_graph.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <stdlib.h>
#include <string.h>

#include "impact_language.h"
#include "impact_parser.h"
#include "impact_resolver.h"

/**
 * 解析支持语言的仓库文件
 *
 * @param repo 仓库
 * @param combined 合并路径索引
 * @param is_real 真实仓库文件标记
 * @param parsed 解析结果数组
 * @param cancel_token 取消令牌
 * @return 0 成功，-1 内存不足，-2 已取消
 */
int impact_parse_repository_files(ImpactRepo* repo, const ImpactPathIndex* combined,
                                  const int* is_real, ImpactParsedFile* parsed,
                                  const AtpCancelToken* cancel_token) {
    int index;

    for (index = 0; index < combined->count; ++index) {
        const char* path;
        ImpactLanguage language;
        char* content = NULL;
        size_t size = 0U;

        // 逐文件检查取消：大仓库解析耗时可被取消或超时中断
        if (atp_cancel_requested(cancel_token) != 0) {
            return -2;
        }
        if (!is_real[index]) {
            continue;
        }

        path = impact_path_index_get(combined, index);
        language = impact_language_of_path(path);
        if (language == IMPACT_LANGUAGE_UNKNOWN) {
            continue;
        }
        if (impact_repo_read_file(repo, path, &content, &size) != 0) {
            continue;
        }
        if (impact_parse_file(language, content, size, &parsed[index]) != 0) {
            free(content);
            return -1;
        }
        free(content);
    }

    return 0;
}

/**
 * 构建依赖图
 *
 * @param combined 合并路径索引
 * @param parsed 解析结果数组
 * @param graph 输出依赖图
 * @return 0 成功，-1 内存不足
 */
int impact_build_graph(const ImpactPathIndex* combined, const ImpactParsedFile* parsed,
                       DependencyGraph** graph) {
    int index;

    if (dependency_graph_create(combined->count, graph) != 0) {
        return -1;
    }

    for (index = 0; index < combined->count; ++index) {
        const char* from_path = impact_path_index_get(combined, index);
        ImpactLanguage language;
        int dependency_index;

        if (parsed[index].dependency_count == 0) {
            continue;
        }
        language = impact_language_of_path(from_path);

        for (dependency_index = 0; dependency_index < parsed[index].dependency_count;
             ++dependency_index) {
            const ImpactDependency* dependency = &parsed[index].dependencies[dependency_index];
            int targets[IMPACT_MAX_RESOLVED_TARGETS];
            int target_count;
            int target_index;

            target_count = impact_resolver_resolve(
                combined, language, from_path, dependency->specifier,
                (int)strlen(dependency->specifier), targets, IMPACT_MAX_RESOLVED_TARGETS);

            for (target_index = 0; target_index < target_count; ++target_index) {
                if (targets[target_index] == index) {
                    continue;
                }
                if (dependency_graph_add_edge(*graph, index, targets[target_index]) != 0) {
                    return -1;
                }
            }
        }
    }

    return 0;
}

#endif /* ATP_HAVE_LIBGIT2 */
