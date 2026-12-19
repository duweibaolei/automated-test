/**
 * @file impact_analyzer.c
 * 影响分析模块实现
 * <p>
 * 负责编排：打开仓库 → 解析支持语言的 import/include/require 与符号 → 构建依赖图 →
 * 反向闭包 → 组装 ScopeImpact。解析、路径解析、图与结果组装分别在同目录其他文件中。
 * </p>
 * <p>
 * 错误码
 * - 400 入参错误
 * - 401 凭证失败
 * - 404 分支或修订不存在
 * - 501 没有可分析的语言，或未编译 libgit2
 * - 502 仓库不可达
 * - 500 内部错误
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_analyzer.h"
#include "common/engine_status.h"
#include "common/engine_messages.h"
#include "common/string/engine_string.h"
#include "impact_error.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "dependency_graph.h"
#include "impact_analysis_graph.h"
#include "impact_analysis_internal.h"
#include "impact_internal.h"
#include "impact_language.h"
#include "impact_path_index.h"
#include "impact_repo.h"
#include "impact_result.h"

/** 反向闭包最大深度 */
#define IMPACT_MAX_DEPTH 3

/** 反向闭包最大节点数 */
#define IMPACT_MAX_CLOSURE 500

/** 单次请求变更文件上限 */
#define IMPACT_MAX_CHANGED 500

/**
 * 规范化变更文件路径
 * <p>
 * 统一分隔符、去掉前导 './' 与 '/'，使入参与仓库树路径可比。
 * </p>
 *
 * @param input 输入路径
 * @param out 输出缓冲区
 * @param capacity 容量
 */
static void normalize_changed_path(const char* input, char* out, size_t capacity) {
    size_t length = 0U;
    const char* cursor = input;

    if (capacity == 0U) {
        return;
    }
    out[0] = '\0';
    if (input == NULL) {
        return;
    }

    while (cursor[0] == '.' && cursor[1] == '/') {
        cursor += 2;
    }
    while (cursor[0] == '/') {
        ++cursor;
    }

    while (*cursor != '\0' && length + 1U < capacity) {
        out[length] = (*cursor == '\\') ? '/' : *cursor;
        ++length;
        ++cursor;
    }
    out[length] = '\0';
}

/**
 * 执行影响范围分析
 *
 * @param repo_id 仓库ID
 * @param repo_url 仓库URL
 * @param branch 分支名称
 * @param end_commit 结束提交（可为 NULL，作为优先修订）
 * @param changed_files 变更文件列表（含行号）
 * @param changed_file_count 变更文件数量
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @return 影响分析结果
 */
ImpactResult impact_analyzer_analyze(
    long long repo_id,
    const char* repo_url,
    const char* branch,
    const char* end_commit,
    const ImpactChangedFile* changed_files,
    int changed_file_count,
    const char* credential_type,
    const char* credential_key
) {
    return impact_analyzer_analyze_cancelable(repo_id, repo_url, branch, end_commit,
                                              changed_files, changed_file_count,
                                              credential_type, credential_key, NULL);
}

/**
 * 执行影响范围分析，支持取消
 *
 * @param repo_id 仓库ID
 * @param repo_url 仓库URL
 * @param branch 分支名称
 * @param end_commit 结束提交（可为 NULL，作为优先修订）
 * @param changed_files 变更文件列表（含行号）
 * @param changed_file_count 变更文件数量
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param cancel_token 取消令牌
 * @return 影响分析结果
 */
ImpactResult impact_analyzer_analyze_cancelable(
    long long repo_id,
    const char* repo_url,
    const char* branch,
    const char* end_commit,
    const ImpactChangedFile* changed_files,
    int changed_file_count,
    const char* credential_type,
    const char* credential_key,
    const AtpCancelToken* cancel_token
) {
    ImpactResult result = impact_make_error(ENGINE_INTERNAL_ERROR, "影响分析未完成");
    ImpactResultBuilder builder;
    ImpactRepo* repo = NULL;
    ImpactPathIndex combined;
    ImpactPathIndex virtuals;
    ImpactParsedFile* parsed = NULL;
    DependencyGraph* graph = NULL;

    // 进入耗时流程前先响应已到达的取消
    if (atp_cancel_requested(cancel_token) != 0) {
        return impact_make_error(ENGINE_REQUEST_CANCELLED, ATP_ENGINE_MSG_REQUEST_CANCELLED);
    }
    DependencyGraphHit* hits = NULL;
    char** normalized = NULL;
    int* changed_indices = NULL;
    int* is_real = NULL;
    int* is_changed = NULL;
    int* seeds = NULL;
    int combined_count = 0;
    int seed_count = 0;
    int skipped_count = 0;
    int symbol_total = 0;
    int impacted_total = 0;
    int hit_count = 0;
    int index;
    int code = ENGINE_INTERNAL_ERROR;
    int anchor_fallback = 0;
    const char* resolved_revision = "";
    const char* message = "影响分析未完成";

    if (repo_url == NULL || repo_url[0] == '\0') {
        return impact_make_error(ENGINE_BAD_REQUEST, ATP_ENGINE_MSG_REPO_URL_REQUIRED);
    }
    if (changed_files == NULL || changed_file_count <= 0) {
        return impact_make_error(ENGINE_BAD_REQUEST,
                                 "变更文件列表不能为空");
    }
    if (changed_file_count > IMPACT_MAX_CHANGED) {
        changed_file_count = IMPACT_MAX_CHANGED;
    }

    impact_result_builder_init(&builder);
    impact_path_index_init(&combined);
    impact_path_index_init(&virtuals);

    if (impact_repo_open(repo_url, branch, end_commit, credential_type, credential_key, repo_id,
                         &repo, &code, &message) != 0) {
        result = impact_make_error(code, message);
        goto cleanup;
    }

    anchor_fallback = impact_repo_anchor_fallback(repo);
    resolved_revision = impact_repo_resolved_revision(repo);

    {
        const ImpactPathIndex* repo_paths = impact_repo_paths(repo);
        int normalized_index;

        if (impact_path_index_clone(&combined, repo_paths) != 0) {
            goto out_of_memory;
        }

        normalized = (char**)calloc((size_t)changed_file_count, sizeof(char*));
        changed_indices = (int*)malloc((size_t)changed_file_count * sizeof(int));
        if (normalized == NULL || changed_indices == NULL) {
            goto out_of_memory;
        }

        for (normalized_index = 0; normalized_index < changed_file_count; ++normalized_index) {
            char buffer[IMPACT_PATH_CAPACITY];

            changed_indices[normalized_index] = -1;
            if (changed_files[normalized_index].file_path == NULL) {
                ++skipped_count;
                continue;
            }
            normalize_changed_path(changed_files[normalized_index].file_path, buffer,
                                   sizeof(buffer));
            if (buffer[0] == '\0' || !impact_language_is_supported(buffer)) {
                ++skipped_count;
                continue;
            }
            normalized[normalized_index] = atp_strdup(buffer);
            if (normalized[normalized_index] == NULL) {
                goto out_of_memory;
            }
            if (impact_path_index_find(repo_paths, buffer) < 0) {
                (void)impact_path_index_add(&virtuals, buffer);
            }
        }

        // 已删除的变更文件不在分支树中，仍作为图节点参与反向依赖，避免漏掉调用方
        impact_path_index_sort(&virtuals);
        for (normalized_index = 0; normalized_index < virtuals.count; ++normalized_index) {
            if (normalized_index > 0 &&
                strcmp(virtuals.paths[normalized_index], virtuals.paths[normalized_index - 1]) ==
                    0) {
                continue;
            }
            if (impact_path_index_add(&combined, virtuals.paths[normalized_index]) != 0) {
                goto out_of_memory;
            }
        }
        impact_path_index_sort(&combined);
        combined_count = combined.count;

        is_real = (int*)calloc((size_t)(combined_count > 0 ? combined_count : 1), sizeof(int));
        is_changed = (int*)calloc((size_t)(combined_count > 0 ? combined_count : 1), sizeof(int));
        seeds = (int*)malloc((size_t)(combined_count > 0 ? combined_count : 1) * sizeof(int));
        parsed = (ImpactParsedFile*)calloc((size_t)(combined_count > 0 ? combined_count : 1),
                                          sizeof(ImpactParsedFile));
        if (is_real == NULL || is_changed == NULL || seeds == NULL || parsed == NULL) {
            goto out_of_memory;
        }

        for (normalized_index = 0; normalized_index < combined_count; ++normalized_index) {
            impact_parsed_file_init(&parsed[normalized_index]);
            is_real[normalized_index] =
                impact_path_index_find(repo_paths, combined.paths[normalized_index]) >= 0 ? 1 : 0;
        }
    }

    if (impact_parse_repository_files(repo, &combined, is_real, parsed, cancel_token) != 0) {
        if (atp_cancel_requested(cancel_token) != 0) {
            result = impact_make_error(ENGINE_REQUEST_CANCELLED, ATP_ENGINE_MSG_REQUEST_CANCELLED);
            goto cleanup;
        }
        goto out_of_memory;
    }

    // 解析变更文件下标，未支持或无法定位的输入被忽略
    for (index = 0; index < changed_file_count; ++index) {
        int found;
        int duplicate = 0;
        int cursor;

        if (normalized[index] == NULL) {
            continue;
        }
        found = impact_path_index_find(&combined, normalized[index]);
        if (found < 0) {
            continue;
        }
        for (cursor = 0; cursor < index; ++cursor) {
            if (changed_indices[cursor] == found) {
                duplicate = 1;
                break;
            }
        }
        if (duplicate) {
            continue;
        }
        changed_indices[index] = found;
        seeds[seed_count] = found;
        is_changed[found] = 1;
        ++seed_count;
    }

    if (seed_count == 0) {
        result = impact_make_error(
            ENGINE_NOT_IMPLEMENTED, impact_set_error(
                     "变更文件均不属于当前支持的语言（支持：%s）",
                     impact_language_supported_extensions()));
        goto cleanup;
    }

    if (impact_build_graph(&combined, parsed, &graph) != 0) {
        goto out_of_memory;
    }

    // 变更文件条目
    for (index = 0; index < changed_file_count; ++index) {
        if (changed_indices[index] < 0) {
            continue;
        }
        if (impact_append_changed_entries(&builder, graph, &combined, parsed, changed_indices[index],
                                          &changed_files[index], end_commit, anchor_fallback,
                                          resolved_revision, &symbol_total) != 0) {
            goto out_of_memory;
        }
    }

    // 反向闭包条目
    if (dependency_graph_reverse_closure(graph, seeds, seed_count, IMPACT_MAX_DEPTH,
                                         IMPACT_MAX_CLOSURE, &hits, &hit_count) != 0) {
        goto out_of_memory;
    }
    if (impact_append_impacted_entries(&builder, graph, &combined, parsed, hits, hit_count, is_changed,
                                       seeds, seed_count, &impacted_total) != 0) {
        goto out_of_memory;
    }

    result.code = ENGINE_OK;
    {
        char anchor_note[192];

        anchor_note[0] = '\0';
        if (anchor_fallback) {
            (void)snprintf(anchor_note, sizeof(anchor_note),
                           " [锚点回退：未找到结束提交 %s，已解析 %s]",
                           (end_commit != NULL && end_commit[0] != '\0') ? end_commit : "?",
                           (resolved_revision != NULL && resolved_revision[0] != '\0')
                               ? resolved_revision
                               : "HEAD");
        } else if (end_commit != NULL && end_commit[0] != '\0') {
            (void)snprintf(anchor_note, sizeof(anchor_note), " [结束提交锚点：%s]",
                           end_commit);
        }

        result.message = impact_set_error(
            "影响分析完成：变更 %d 个文件，下游影响 %d 个文件，%d 个符号，"
            "跳过 %d 个文件%s",
            seed_count, impacted_total, symbol_total, skipped_count, anchor_note);
    }
    impact_result_builder_attach(&builder, &result);
    goto cleanup;

out_of_memory:
    result = impact_make_error(ENGINE_INTERNAL_ERROR, "内存不足或内部错误");

cleanup:
    free(hits);
    free(seeds);
    free(is_changed);
    free(is_real);
    dependency_graph_free(graph);
    if (parsed != NULL) {
        for (index = 0; index < combined_count; ++index) {
            impact_parsed_file_release(&parsed[index]);
        }
        free(parsed);
    }
    if (normalized != NULL) {
        for (index = 0; index < changed_file_count; ++index) {
            free(normalized[index]);
        }
        free(normalized);
    }
    free(changed_indices);
    impact_path_index_release(&virtuals);
    impact_path_index_release(&combined);
    impact_repo_close(repo);
    impact_result_builder_release(&builder);

    return result;
}

#else /* ATP_HAVE_LIBGIT2 */

/**
 * 执行影响范围分析（未编译 libgit2 支持）
 *
 * @param repo_id 仓库ID
 * @param repo_url 仓库URL
 * @param branch 分支名称
 * @param end_commit 结束提交
 * @param changed_files 变更文件列表（含行号）
 * @param changed_file_count 变更文件数量
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @return 错误结果
 */
ImpactResult impact_analyzer_analyze_cancelable(
    long long repo_id,
    const char* repo_url,
    const char* branch,
    const char* end_commit,
    const ImpactChangedFile* changed_files,
    int changed_file_count,
    const char* credential_type,
    const char* credential_key,
    const AtpCancelToken* cancel_token
) {
    // 抑制未使用参数警告
    (void)repo_id;
    (void)repo_url;
    (void)branch;
    (void)end_commit;
    (void)changed_files;
    (void)changed_file_count;
    (void)credential_type;
    (void)credential_key;
    (void)cancel_token;

    return impact_make_error(ENGINE_NOT_IMPLEMENTED,
                             ATP_ENGINE_MSG_LIBGIT2_NOT_COMPILED);
}

/**
 * 执行影响范围分析（未启用 libgit2 时的降级实现）
 *
 * @param repo_id 仓库ID
 * @param repo_url 仓库URL
 * @param branch 分支名称
 * @param end_commit 结束提交
 * @param changed_files 变更文件列表
 * @param changed_file_count 变更文件数量
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @return 错误结果
 */
ImpactResult impact_analyzer_analyze(
    long long repo_id,
    const char* repo_url,
    const char* branch,
    const char* end_commit,
    const ImpactChangedFile* changed_files,
    int changed_file_count,
    const char* credential_type,
    const char* credential_key
) {
    return impact_analyzer_analyze_cancelable(repo_id, repo_url, branch, end_commit,
                                              changed_files, changed_file_count,
                                              credential_type, credential_key, NULL);
}

#endif /* ATP_HAVE_LIBGIT2 */
