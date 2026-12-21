/**
 * @file diff_engine.c
 * Diff 计算模块实现（基于 libgit2 内置 xdiff）
 * <p>
 * 只负责编排：克隆仓库、解析提交区间、计算差异、组装结果。
 * 临时目录、遍历回调与错误结果构造分别由 diff_temp_dir / diff_callbacks /
 * diff_error 负责，Git 凭证和错误描述复用 src/git 模块。
 * </p>
 * <p>
 * 内存约定遵循 diff_types.h：file_path、change_type、changed_lines、file_diffs
 * 由收集器分配，调用方通过 diff_result_free 释放（唯一释放实现）；
 * message 指向静态字符串或线程局部缓冲区，禁止释放。
 * </p>
 *
 * @Author ByDWL
 */

#include "diff_engine.h"

#include <stddef.h>
#include <stdio.h>

#include "common/engine_status.h"
#include "common/engine_messages.h"
#include "common/engine_constants.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <stdlib.h>
#include <string.h>

#include <git2.h>

#include "diff_callbacks.h"
#include "diff_patch_budget.h"
#include "diff_error.h"
#include "diff_temp_dir.h"
#include "common/engine_status.h"
#include "common/string/engine_string.h"
#include "git/git_credentials.h"
#include "git/git_error.h"
#include "git/repo_cache.h"

/** 成功消息（静态字符串） */
static const char ATP_DIFF_SUCCESS_MESSAGE[] = "已通过 libgit2 xdiff 完成差异计算";

/** 无差异消息（静态字符串） */
static const char ATP_DIFF_EMPTY_MESSAGE[] = "给定提交之间没有差异";

/**
 * Diff 计算上下文
 * <p>
 * 统一持有所有需要释放的句柄与临时目录，保证只有一处清理逻辑。
 * </p>
 */
typedef struct {
    git_repository* repository;     /**< 仓库句柄 */
    git_object* start_object;       /**< 起始提交对象 */
    git_object* end_object;         /**< 结束提交对象 */
    git_tree* start_tree;           /**< 起始树 */
    git_tree* end_tree;             /**< 结束树 */
    git_diff* diff;                 /**< 差异对象 */
    DiffCollector collector;        /**< 结果收集器 */
    char temp_path[DIFF_TEMP_PATH_SIZE]; /**< 临时目录 */
    int has_temp_path;              /**< 是否已生成临时目录 */
    int libgit2_ready;              /**< 是否已初始化 libgit2 */
} DiffContext;

/**
 * 初始化上下文
 *
 * @param context 上下文
 */
static void diff_context_init(DiffContext* context) {
    memset(context, 0, sizeof(*context));
}

/**
 * 释放上下文持有的全部资源
 * <p>
 * 唯一出口：成功路径把结果所有权移交给调用方后同样走这里，避免重复清理代码。
 * </p>
 *
 * @param context 上下文
 */
static void diff_context_release(DiffContext* context) {
    git_diff_free(context->diff);
    git_tree_free(context->start_tree);
    git_tree_free(context->end_tree);
    git_object_free(context->start_object);
    git_object_free(context->end_object);
    git_repository_free(context->repository);

    diff_collector_discard(&context->collector);

    if (context->has_temp_path) {
        // 删除结果需要可见：失败时残留目录会随调用次数累积
        if (diff_temp_dir_remove(context->temp_path) != 0) {
            fprintf(stderr, "[atp-engine] diff 临时目录清理失败，需人工处理\n");
        }
    }
    if (context->libgit2_ready) {
        git_libgit2_shutdown();
    }
}

/**
 * 执行代码差异计算，支持取消
 *
 * @param repo_id 仓库ID
 * @param repo_url 仓库URL
 * @param branch 分支名称
 * @param start_commit 起始提交
 * @param end_commit 结束提交
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param cancel_token 取消令牌，可为 NULL
 * @return Diff 计算结果
 */
DiffResult diff_engine_compute_cancelable(
    long long repo_id,
    const char* repo_url,
    const char* branch,
    const char* start_commit,
    const char* end_commit,
    const char* credential_type,
    const char* credential_key,
    const AtpCancelToken* cancel_token
) {
    DiffResult result;
    DiffContext context;
    RepoCacheResult repo_session;
    git_diff_options diff_options = GIT_DIFF_OPTIONS_INIT;
    git_diff_find_options find_options = GIT_DIFF_FIND_OPTIONS_INIT;
    git_object* start_tree_object = NULL;
    git_object* end_tree_object = NULL;
    const char* end_revision;
    int delta_count;
    int rc;

    // ---------- 参数校验 ----------
    if (repo_url == NULL || repo_url[0] == '\0') {
        return diff_make_error(ENGINE_BAD_REQUEST, ATP_ENGINE_MSG_REPO_URL_REQUIRED);
    }
    if (start_commit == NULL || start_commit[0] == '\0') {
        return diff_make_error(ENGINE_BAD_REQUEST, "起始提交不能为空");
    }

    end_revision = (end_commit != NULL && end_commit[0] != '\0')
                       ? end_commit
                       : ((branch != NULL && branch[0] != '\0') ? branch : ATP_GIT_REF_HEAD);

    diff_context_init(&context);
    memset(&repo_session, 0, sizeof(repo_session));
    // 收集器在差异遍历中按文件检查取消
    context.collector.cancel_token = cancel_token;
    result = diff_make_error(ENGINE_INTERNAL_ERROR, "差异计算未完成");

    if (atp_cancel_requested(cancel_token) != 0) {
        return diff_make_error(ENGINE_REQUEST_CANCELLED, ATP_ENGINE_MSG_REQUEST_CANCELLED);
    }

    rc = git_libgit2_init();
    if (rc < 0) {
        return diff_make_error(ENGINE_INTERNAL_ERROR, git_set_error("libgit2 初始化失败：%s", git_last_error_detail()));
    }
    context.libgit2_ready = 1;

    // ---------- 打开仓库（命中缓存时复用，不再重复完整克隆） ----------
    if (repo_cache_open(repo_url, credential_type, credential_key, repo_id,
                        &repo_session) != 0) {
        const char* detail = git_last_error_detail();
        const git_error* error = git_error_last();
        const int error_class = (error != NULL) ? error->klass : GIT_ERROR_NONE;
        const int code = git_error_map_clone(-1, error_class, detail);
        char masked_detail[ATP_URL_MASK_BUFFER_SIZE];
        // 错误文案可能带 user:token@ 形式的克隆地址，返回前统一掩码
        const char* safe_detail =
            atp_mask_url_credentials(detail, masked_detail, sizeof(masked_detail));

        if (code == ENGINE_UNAUTHORIZED) {
            result = diff_make_error(ENGINE_UNAUTHORIZED, git_set_error(
                ATP_ENGINE_MSG_REPO_AUTH_FAILED_FORMAT, safe_detail));
        } else {
            result = diff_make_error(ENGINE_BAD_GATEWAY, git_set_error(
                ATP_ENGINE_MSG_REPO_UNREACHABLE_FORMAT, safe_detail));
        }
        goto cleanup;
    }

    // 缓存命中的目录由后续请求复用，只有独占临时目录才允许删除
    context.repository = repo_session.repository;
    memcpy(context.temp_path, repo_session.path, sizeof(context.temp_path));
    context.has_temp_path = repo_session.cached ? 0 : 1;

    // 克隆可能耗时较长，完成后立即检查取消与截止时间
    if (atp_cancel_requested(cancel_token) != 0) {
        result = diff_make_error(ENGINE_REQUEST_CANCELLED, ATP_ENGINE_MSG_REQUEST_CANCELLED);
        goto cleanup;
    }

    // ---------- 解析提交 ----------
    rc = git_revparse_single(&context.start_object, context.repository, start_commit);
    if (rc != 0) {
        result = diff_make_error(ENGINE_NOT_FOUND, git_set_error(
            "起始提交 '%s' 不存在：%s", start_commit, git_last_error_detail()));
        goto cleanup;
    }

    rc = git_revparse_single(&context.end_object, context.repository, end_revision);
    if (rc != 0) {
        result = diff_make_error(ENGINE_NOT_FOUND, git_set_error(
            "结束提交 '%s' 不存在：%s", end_revision, git_last_error_detail()));
        goto cleanup;
    }

    rc = git_object_peel(&start_tree_object, context.start_object, GIT_OBJECT_TREE);
    if (rc != 0) {
        result = diff_make_error(ENGINE_UNPROCESSABLE_ENTITY, git_set_error(
            "起始提交不是树对象：%s", git_last_error_detail()));
        goto cleanup;
    }
    context.start_tree = (git_tree*)start_tree_object;

    rc = git_object_peel(&end_tree_object, context.end_object, GIT_OBJECT_TREE);
    if (rc != 0) {
        result = diff_make_error(ENGINE_UNPROCESSABLE_ENTITY, git_set_error(
            "结束提交不是树对象：%s", git_last_error_detail()));
        goto cleanup;
    }
    context.end_tree = (git_tree*)end_tree_object;

    // ---------- 计算差异 ----------
    diff_options.flags = GIT_DIFF_INCLUDE_TYPECHANGE;

    rc = git_diff_tree_to_tree(&context.diff, context.repository, context.start_tree,
                               context.end_tree, &diff_options);
    if (rc != 0) {
        result = diff_make_error(ENGINE_INTERNAL_ERROR, git_set_error(
            "差异计算失败：%s", git_last_error_detail()));
        goto cleanup;
    }

    // 重命名识别
    find_options.flags = GIT_DIFF_FIND_RENAMES;
    rc = git_diff_find_similar(context.diff, &find_options);
    if (rc != 0) {
        // 重命名识别失败不阻断统计
        rc = 0;
    }

    delta_count = (int)git_diff_num_deltas(context.diff);

    result.code = ENGINE_OK;
    result.message = ATP_DIFF_SUCCESS_MESSAGE;
    result.file_diff_count = 0;
    result.file_diffs = NULL;
    result.patch_truncated = 0;

    if (delta_count == 0) {
        result.message = ATP_DIFF_EMPTY_MESSAGE;
        goto cleanup;
    }

    context.collector.files = (FileDiff*)calloc((size_t)delta_count, sizeof(FileDiff));
    context.collector.capacities = (int*)calloc((size_t)delta_count, sizeof(int));
    context.collector.added_capacities = (int*)calloc((size_t)delta_count, sizeof(int));
    context.collector.removed_capacities = (int*)calloc((size_t)delta_count, sizeof(int));
    context.collector.patch_capacities = (int*)calloc((size_t)delta_count, sizeof(int));
    context.collector.patch_total_bytes = 0;
    context.collector.patch_truncated = 0;
    context.collector.file_count = delta_count;
    context.collector.current_index = 0;
    context.collector.failed = 0;

    if (context.collector.files == NULL || context.collector.capacities == NULL ||
        context.collector.added_capacities == NULL ||
        context.collector.removed_capacities == NULL ||
        context.collector.patch_capacities == NULL) {
        result = diff_make_error(ENGINE_INTERNAL_ERROR, "构建差异结果时内存不足");
        goto cleanup;
    }

    rc = git_diff_foreach(context.diff, diff_file_cb, NULL, diff_hunk_cb, diff_line_cb,
                          &context.collector);
    if (context.collector.cancelled != 0) {
        result = diff_make_error(ENGINE_REQUEST_CANCELLED, ATP_ENGINE_MSG_REQUEST_CANCELLED);
        goto cleanup;
    }
    if (rc != 0 || context.collector.failed != 0) {
        result = diff_make_error(ENGINE_INTERNAL_ERROR, git_set_error(
            "差异遍历失败：%s", git_last_error_detail()));
        goto cleanup;
    }

    // 遍历结束后按变更规模降序分配 2MB 总量预算
    diff_collector_apply_total_budget(&context.collector);

    // 所有权移交调用方：收集器指针置空，清理出口不再释放
    free(context.collector.capacities);
    free(context.collector.added_capacities);
    free(context.collector.removed_capacities);
    free(context.collector.patch_capacities);
    context.collector.capacities = NULL;
    context.collector.added_capacities = NULL;
    context.collector.removed_capacities = NULL;
    context.collector.patch_capacities = NULL;
    result.file_diffs = context.collector.files;
    result.file_diff_count = delta_count;
    result.patch_truncated = context.collector.patch_truncated;
    context.collector.files = NULL;

cleanup:
    diff_context_release(&context);
    return result;
}

#else /* ATP_HAVE_LIBGIT2 */

/**
 * 执行代码差异计算（未编译 libgit2 支持）
 *
 * @param repo_id 仓库ID
 * @param repo_url 仓库URL
 * @param branch 分支名称
 * @param start_commit 起始提交
 * @param end_commit 结束提交
 * @param cancel_token 取消令牌
 * @return 错误结果
 */
DiffResult diff_engine_compute_cancelable(
    long long repo_id,
    const char* repo_url,
    const char* branch,
    const char* start_commit,
    const char* end_commit,
    const char* credential_type,
    const char* credential_key,
    const AtpCancelToken* cancel_token
) {
    DiffResult result;

    result.code = ENGINE_NOT_IMPLEMENTED;
    result.message = ATP_ENGINE_MSG_LIBGIT2_NOT_COMPILED;
    result.file_diff_count = 0;
    result.file_diffs = NULL;
    result.patch_truncated = 0;

    // 抑制未使用参数警告
    (void)repo_id;
    (void)repo_url;
    (void)branch;
    (void)start_commit;
    (void)end_commit;
    (void)credential_type;
    (void)credential_key;
    (void)cancel_token;

    return result;
}

#endif /* ATP_HAVE_LIBGIT2 */

/**
 * 执行代码差异计算
 * <p>
 * 无取消令牌的兼容入口，两个编译分支共用；取消语义统一由
 * diff_engine_compute_cancelable 承担。
 * </p>
 *
 * @param repo_id 仓库ID
 * @param repo_url 仓库URL
 * @param branch 分支名称
 * @param start_commit 起始提交
 * @param end_commit 结束提交
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @return Diff 计算结果
 */
DiffResult diff_engine_compute(
    long long repo_id,
    const char* repo_url,
    const char* branch,
    const char* start_commit,
    const char* end_commit,
    const char* credential_type,
    const char* credential_key
) {
    return diff_engine_compute_cancelable(repo_id, repo_url, branch, start_commit,
                                          end_commit, credential_type, credential_key,
                                          NULL);
}
