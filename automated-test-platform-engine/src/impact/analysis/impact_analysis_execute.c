/**
 * @file impact_analysis_execute.c
 * 影响分析执行阶段实现
 * <p>
 * 负责构建依赖图、追加变更与受影响条目、应用前端路由映射并生成结果消息。
 * </p>
 *
 * @Author ByDWL
 */

#include "analysis/impact_analysis_state.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <stdio.h>

#include "common/engine_constants.h"
#include "common/engine_status.h"
#include "impact/impact_analysis_graph.h"
#include "impact/impact_analysis_internal.h"
#include "impact/impact_constants.h"
#include "impact/impact_error.h"

/**
 * 追加全部变更文件条目
 *
 * @param state 状态
 * @param changed_files 变更文件列表
 * @return 0 成功，-1 内存不足
 */
static int impact_execute_append_changed(ImpactAnalysisState* state,
                                         const ImpactChangedFile* changed_files) {
    int index;

    for (index = 0; index < state->changed_file_count; ++index) {
        if (state->changed_indices[index] < 0) {
            continue;
        }
        if (impact_append_changed_entries(&state->builder, state->graph,
                                          &state->combined, state->parsed,
                                          state->changed_indices[index],
                                          &changed_files[index],
                                          state->requested_end_commit,
                                          state->anchor_fallback,
                                          state->resolved_revision,
                                          &state->symbol_total) != 0) {
            return -1;
        }
    }
    return 0;
}

/**
 * 生成影响分析完成消息
 *
 * @param state 状态
 * @param result 输出结果
 */
static void impact_execute_format_message(ImpactAnalysisState* state,
                                          ImpactResult* result) {
    char anchor_note[ATP_BUFFER_SIZE_FRAGMENT];

    anchor_note[0] = '\0';
    if (state->anchor_fallback) {
        (void)snprintf(anchor_note, sizeof(anchor_note),
                       " [锚点回退：未找到结束提交 %s，已解析 %s]",
                       (state->requested_end_commit != NULL &&
                        state->requested_end_commit[0] != '\0')
                           ? state->requested_end_commit
                           : "?",
                       (state->resolved_revision != NULL &&
                        state->resolved_revision[0] != '\0')
                           ? state->resolved_revision
                           : ATP_GIT_REF_HEAD);
    } else if (state->requested_end_commit != NULL &&
               state->requested_end_commit[0] != '\0') {
        (void)snprintf(anchor_note, sizeof(anchor_note), " [结束提交锚点：%s]",
                       state->requested_end_commit);
    }
    result->message = impact_set_error(
        "影响分析完成：变更 %d 个文件，下游影响 %d 个文件，%d 个符号，"
        "跳过 %d 个文件%s",
        state->seed_count, state->impacted_total, state->symbol_total,
        state->skipped_count, anchor_note);
}

/**
 * 执行阶段：构建依赖图、组装条目并输出结果
 *
 * @param state 已准备完成的状态
 * @param changed_files 变更文件列表
 * @param result 输出影响分析结果
 * @return 0 成功，-1 内存不足或内部错误
 */
int impact_analysis_execute(ImpactAnalysisState* state,
                            const ImpactChangedFile* changed_files,
                            ImpactResult* result) {
    if (impact_build_graph(&state->combined, state->parsed, &state->graph) != 0 ||
        impact_execute_append_changed(state, changed_files) != 0) {
        return -1;
    }
    if (dependency_graph_reverse_closure(state->graph, state->seeds,
                                         state->seed_count, IMPACT_MAX_DEPTH,
                                         IMPACT_MAX_CLOSURE, &state->hits,
                                         &state->hit_count) != 0) {
        return -1;
    }
    if (impact_append_impacted_entries(&state->builder, state->graph,
                                       &state->combined, state->parsed,
                                       state->hits, state->hit_count,
                                       state->is_changed, state->seeds,
                                       state->seed_count,
                                       &state->impacted_total) != 0 ||
        impact_route_map_apply(&state->builder, &state->route_map) != 0) {
        return -1;
    }
    result->code = ENGINE_OK;
    impact_execute_format_message(state, result);
    impact_result_builder_attach(&state->builder, result);
    return 0;
}

#else
/** 未启用 libgit2 时占位，避免空翻译单元告警 */
typedef int impact_analysis_execute_not_built;
#endif /* ATP_HAVE_LIBGIT2 */
