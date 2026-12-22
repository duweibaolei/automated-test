/**
 * @file impact_analysis_prepare.c
 * 影响分析准备阶段实现
 * <p>
 * 负责仓库打开、路由映射、变更路径规范化、合并节点构造、源码解析与种子定位，
 * 不包含依赖图组装与结果条目输出。
 * </p>
 *
 * @Author ByDWL
 */

#include "analysis/impact_analysis_state.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <stdlib.h>
#include <string.h>

#include "common/engine_messages.h"
#include "common/engine_status.h"
#include "common/string/engine_string.h"
#include "impact/impact_analysis_graph.h"
#include "impact/impact_constants.h"
#include "impact/impact_error.h"
#include "impact/impact_language.h"

/** 内存不足默认错误码 */
#define IMPACT_PREPARE_CODE_INTERNAL ENGINE_INTERNAL_ERROR

/** 内存不足默认消息 */
static const char IMPACT_PREPARE_INTERNAL_MESSAGE[] = "内存不足或内部错误";

/**
 * 初始化空状态
 *
 * @param state 状态
 */
void impact_analysis_state_init(ImpactAnalysisState* state) {
    memset(state, 0, sizeof(*state));
    impact_result_builder_init(&state->builder);
    impact_route_map_init(&state->route_map);
    impact_path_index_init(&state->combined);
    impact_path_index_init(&state->virtuals);
}

/**
 * 释放状态持有的全部内存与句柄
 *
 * @param state 状态
 */
void impact_analysis_state_release(ImpactAnalysisState* state) {
    int index;

    if (state == NULL) {
        return;
    }
    free(state->hits);
    free(state->seeds);
    free(state->is_changed);
    free(state->is_real);
    dependency_graph_free(state->graph);
    if (state->parsed != NULL) {
        for (index = 0; index < state->combined_count; ++index) {
            impact_parsed_file_release(&state->parsed[index]);
        }
        free(state->parsed);
    }
    if (state->normalized != NULL) {
        for (index = 0; index < state->changed_file_count; ++index) {
            free(state->normalized[index]);
        }
        free(state->normalized);
    }
    free(state->changed_indices);
    impact_path_index_release(&state->virtuals);
    impact_path_index_release(&state->combined);
    impact_route_map_release(&state->route_map);
    impact_repo_close(state->repo);
    impact_result_builder_release(&state->builder);
    memset(state, 0, sizeof(*state));
}

/**
 * 准备仓库并构建前端路由映射
 *
 * @param state 状态
 * @param repo_id 仓库 ID
 * @param repo_url 仓库 URL
 * @param branch 分支名称
 * @param end_commit 结束提交
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param out_code 输出错误码
 * @param out_message 输出错误消息
 * @return 0 成功，-1 失败
 */
static int impact_prepare_repo(ImpactAnalysisState* state,
                               long long repo_id,
                               const char* repo_url,
                               const char* branch,
                               const char* end_commit,
                               const char* credential_type,
                               const char* credential_key,
                               int* out_code,
                               const char** out_message) {
    if (impact_repo_open(repo_url, branch, end_commit, credential_type,
                         credential_key, repo_id, &state->repo, out_code,
                         out_message) != 0) {
        return -1;
    }
    state->anchor_fallback = impact_repo_anchor_fallback(state->repo);
    state->resolved_revision = impact_repo_resolved_revision(state->repo);
    // 前端路由映射在代码分析阶段解析，供页面范围回填真实路由路径
    if (impact_route_map_build(state->repo, impact_repo_paths(state->repo),
                               &state->route_map) != 0) {
        *out_code = IMPACT_PREPARE_CODE_INTERNAL;
        *out_message = IMPACT_PREPARE_INTERNAL_MESSAGE;
        return -1;
    }
    return 0;
}

/**
 * 规范化变更文件路径并收集仓库缺失路径
 *
 * @param state 状态
 * @param repo_paths 仓库路径索引
 * @param changed_files 变更文件列表
 * @param out_code 输出错误码
 * @param out_message 输出错误消息
 * @return 0 成功，-1 内存不足
 */
static int impact_prepare_normalize_changes(ImpactAnalysisState* state,
                                            const ImpactPathIndex* repo_paths,
                                            const ImpactChangedFile* changed_files,
                                            int* out_code,
                                            const char** out_message) {
    int index;

    state->normalized = (char**)calloc((size_t)state->changed_file_count, sizeof(char*));
    state->changed_indices =
        (int*)malloc((size_t)state->changed_file_count * sizeof(int));
    if (state->normalized == NULL || state->changed_indices == NULL) {
        *out_code = IMPACT_PREPARE_CODE_INTERNAL;
        *out_message = IMPACT_PREPARE_INTERNAL_MESSAGE;
        return -1;
    }
    for (index = 0; index < state->changed_file_count; ++index) {
        char buffer[IMPACT_PATH_CAPACITY];

        state->changed_indices[index] = -1;
        if (changed_files[index].file_path == NULL) {
            ++state->skipped_count;
            continue;
        }
        impact_path_index_normalize_input(changed_files[index].file_path, buffer,
                                          sizeof(buffer));
        if (buffer[0] == '\0' || !impact_language_is_supported(buffer)) {
            ++state->skipped_count;
            continue;
        }
        state->normalized[index] = atp_strdup(buffer);
        if (state->normalized[index] == NULL ||
            (impact_path_index_find(repo_paths, buffer) < 0 &&
             impact_path_index_add(&state->virtuals, buffer) != 0)) {
            *out_code = IMPACT_PREPARE_CODE_INTERNAL;
            *out_message = IMPACT_PREPARE_INTERNAL_MESSAGE;
            return -1;
        }
    }
    return 0;
}

/**
 * 合并虚拟路径并分配节点标记与解析结果数组
 *
 * @param state 状态
 * @param repo_paths 仓库路径索引
 * @param out_code 输出错误码
 * @param out_message 输出错误消息
 * @return 0 成功，-1 失败
 */
static int impact_prepare_combined_nodes(ImpactAnalysisState* state,
                                         const ImpactPathIndex* repo_paths,
                                         int* out_code,
                                         const char** out_message) {
    int index;

    // 已删除的变更文件不在分支树中，仍作为图节点参与反向依赖，避免漏掉调用方
    impact_path_index_sort(&state->virtuals);
    for (index = 0; index < state->virtuals.count; ++index) {
        if (index > 0 &&
            strcmp(state->virtuals.paths[index], state->virtuals.paths[index - 1]) == 0) {
            continue;
        }
        if (impact_path_index_add(&state->combined, state->virtuals.paths[index]) != 0) {
            *out_code = IMPACT_PREPARE_CODE_INTERNAL;
            *out_message = IMPACT_PREPARE_INTERNAL_MESSAGE;
            return -1;
        }
    }
    impact_path_index_sort(&state->combined);
    state->combined_count = state->combined.count;

    {
        const size_t node_count = (size_t)(state->combined_count > 0 ? state->combined_count : 1);

        state->is_real = (int*)calloc(node_count, sizeof(int));
        state->is_changed = (int*)calloc(node_count, sizeof(int));
        state->seeds = (int*)malloc(node_count * sizeof(int));
        state->parsed = (ImpactParsedFile*)calloc(node_count, sizeof(ImpactParsedFile));
    }
    if (state->is_real == NULL || state->is_changed == NULL ||
        state->seeds == NULL || state->parsed == NULL) {
        *out_code = IMPACT_PREPARE_CODE_INTERNAL;
        *out_message = IMPACT_PREPARE_INTERNAL_MESSAGE;
        return -1;
    }
    for (index = 0; index < state->combined_count; ++index) {
        impact_parsed_file_init(&state->parsed[index]);
        state->is_real[index] =
            impact_path_index_find(repo_paths, state->combined.paths[index]) >= 0 ? 1 : 0;
    }
    return 0;
}

/**
 * 解析仓库文件
 *
 * @param state 状态
 * @param cancel_token 取消令牌
 * @param out_code 输出错误码
 * @param out_message 输出错误消息
 * @return 0 成功，-1 失败
 */
static int impact_prepare_parse_files(ImpactAnalysisState* state,
                                      const AtpCancelToken* cancel_token,
                                      int* out_code,
                                      const char** out_message) {
    if (impact_parse_repository_files(state->repo, &state->combined,
                                      state->is_real, state->parsed,
                                      cancel_token) == 0) {
        return 0;
    }
    if (atp_cancel_requested(cancel_token) != 0) {
        *out_code = ENGINE_REQUEST_CANCELLED;
        *out_message = ATP_ENGINE_MSG_REQUEST_CANCELLED;
    } else {
        *out_code = IMPACT_PREPARE_CODE_INTERNAL;
        *out_message = IMPACT_PREPARE_INTERNAL_MESSAGE;
    }
    return -1;
}

/**
 * 解析变更文件对应的图节点种子
 *
 * @param state 状态
 * @return 0 成功，-1 没有支持语言的变更文件
 */
static int impact_prepare_resolve_seeds(ImpactAnalysisState* state) {
    int index;

    // 解析变更文件下标，未支持或无法定位的输入被忽略
    for (index = 0; index < state->changed_file_count; ++index) {
        int found;
        int duplicate = 0;
        int cursor;

        if (state->normalized[index] == NULL) {
            continue;
        }
        found = impact_path_index_find(&state->combined, state->normalized[index]);
        if (found < 0) {
            continue;
        }
        for (cursor = 0; cursor < index; ++cursor) {
            if (state->changed_indices[cursor] == found) {
                duplicate = 1;
                break;
            }
        }
        if (duplicate) {
            continue;
        }
        state->changed_indices[index] = found;
        state->seeds[state->seed_count] = found;
        state->is_changed[found] = 1;
        ++state->seed_count;
    }
    return state->seed_count == 0 ? -1 : 0;
}

/**
 * 准备阶段：打开仓库、构建路由映射、解析源码并定位变更种子
 *
 * @param state 状态
 * @param repo_id 仓库 ID
 * @param repo_url 仓库 URL
 * @param branch 分支名称
 * @param end_commit 结束提交
 * @param changed_files 变更文件列表
 * @param changed_file_count 变更文件数量
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param cancel_token 取消令牌
 * @param out_code 输出错误码
 * @param out_message 输出错误消息
 * @return 0 成功，-1 失败
 */
int impact_analysis_prepare(ImpactAnalysisState* state,
                            long long repo_id,
                            const char* repo_url,
                            const char* branch,
                            const char* end_commit,
                            const ImpactChangedFile* changed_files,
                            int changed_file_count,
                            const char* credential_type,
                            const char* credential_key,
                            const AtpCancelToken* cancel_token,
                            int* out_code,
                            const char** out_message) {
    const ImpactPathIndex* repo_paths;

    state->changed_file_count = changed_file_count;
    state->requested_end_commit = end_commit;
    if (impact_prepare_repo(state, repo_id, repo_url, branch, end_commit,
                            credential_type, credential_key, out_code,
                            out_message) != 0) {
        return -1;
    }
    repo_paths = impact_repo_paths(state->repo);
    if (impact_path_index_clone(&state->combined, repo_paths) != 0) {
        *out_code = IMPACT_PREPARE_CODE_INTERNAL;
        *out_message = IMPACT_PREPARE_INTERNAL_MESSAGE;
        return -1;
    }
    if (impact_prepare_normalize_changes(state, repo_paths, changed_files,
                                         out_code, out_message) != 0 ||
        impact_prepare_combined_nodes(state, repo_paths, out_code, out_message) != 0 ||
        impact_prepare_parse_files(state, cancel_token, out_code, out_message) != 0) {
        return -1;
    }
    if (impact_prepare_resolve_seeds(state) != 0) {
        *out_code = ENGINE_NOT_IMPLEMENTED;
        *out_message = impact_set_error(
            "变更文件均不属于当前支持的语言（支持：%s）",
            impact_language_supported_extensions());
        return -1;
    }
    return 0;
}

#else
/** 未启用 libgit2 时占位，避免空翻译单元告警 */
typedef int impact_analysis_prepare_not_built;
#endif /* ATP_HAVE_LIBGIT2 */
