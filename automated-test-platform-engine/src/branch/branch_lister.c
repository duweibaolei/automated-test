/**
 * @file branch_lister.c
 * 远端分支枚举模块实现
 * <p>
 * 通过 libgit2 匿名远端连接读取远端引用，只保留 refs/heads/ 下的分支；
 * HEAD 的符号引用目标决定默认分支。凭证回调与错误描述复用 git 模块，
 * 不维护第二套实现。
 * </p>
 *
 * @Author ByDWL
 */

#include "branch_lister.h"

#include <stddef.h>

#include "common/engine_status.h"
#include "common/engine_messages.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <stdlib.h>
#include <string.h>

#include <git2.h>

#include "git/git_credentials.h"
#include "git/git_error.h"

/** 分支引用前缀 */
#define BRANCH_REF_PREFIX "refs/heads/"

/** 分支引用前缀长度 */
#define BRANCH_REF_PREFIX_LENGTH 11

/** 分支数组初始容量 */
#define BRANCH_INITIAL_CAPACITY 8

/** 成功消息（静态字符串） */
static const char ATP_BRANCH_SUCCESS_MESSAGE[] =
    "已通过 libgit2 枚举远端分支";

/** 空结果消息（静态字符串） */
static const char ATP_BRANCH_EMPTY_MESSAGE[] =
    "远端没有可用分支";

/**
 * 分支枚举上下文
 * <p>
 * 统一持有需要释放的句柄与结果数组，保证只有一处清理逻辑。
 * </p>
 */
typedef struct {
    git_remote* remote;   /**< 远端句柄 */
    BranchInfo* branches; /**< 已收集分支 */
    int count;            /**< 已收集数量 */
    int capacity;         /**< 数组容量 */
    int libgit2_ready;    /**< 是否已初始化 libgit2 */
} BranchContext;

/**
 * 构造错误结果
 *
 * @param code 错误码
 * @param message 静态或线程局部消息
 * @return 分支枚举结果
 */
static BranchListResult branch_make_error(int code, const char* message) {
    BranchListResult result;

    result.code = code;
    result.message = message;
    result.branches = NULL;
    result.branch_count = 0;

    return result;
}

/**
 * 释放上下文中未移交的分支内存
 *
 * @param context 上下文
 */
static void branch_context_release(BranchContext* context) {
    if (context->branches != NULL) {
        for (int index = 0; index < context->count; ++index) {
            free(context->branches[index].name);
        }
        free(context->branches);
        context->branches = NULL;
    }
    context->count = 0;
    context->capacity = 0;

    if (context->remote != NULL) {
        git_remote_free(context->remote);
        context->remote = NULL;
    }
    if (context->libgit2_ready) {
        git_libgit2_shutdown();
        context->libgit2_ready = 0;
    }
}

/**
 * 追加一个分支
 *
 * @param context 上下文
 * @param name 分支名（不含前缀）
 * @return 0 成功，-1 内存不足
 */
static int branch_context_add(BranchContext* context, const char* name) {
    BranchInfo* grown;
    char* copy;
    int next_capacity;
    size_t length;

    if (context->count == context->capacity) {
        next_capacity = context->capacity == 0 ? BRANCH_INITIAL_CAPACITY
                                               : context->capacity * 2;
        grown = (BranchInfo*)realloc(context->branches,
                                     sizeof(BranchInfo) * (size_t)next_capacity);
        if (grown == NULL) {
            return -1;
        }
        context->branches = grown;
        context->capacity = next_capacity;
    }

    length = strlen(name) + 1U;
    copy = (char*)malloc(length);
    if (copy == NULL) {
        return -1;
    }
    memcpy(copy, name, length);

    context->branches[context->count].name = copy;
    context->branches[context->count].is_default = 0;
    context->count += 1;

    return 0;
}

/**
 * 分支排序：默认分支置首，其余按名称升序
 *
 * @param left 左值
 * @param right 右值
 * @return 比较结果
 */
static int branch_compare(const void* left, const void* right) {
    const BranchInfo* left_branch = (const BranchInfo*)left;
    const BranchInfo* right_branch = (const BranchInfo*)right;

    if (left_branch->is_default != right_branch->is_default) {
        return left_branch->is_default != 0 ? -1 : 1;
    }
    return strcmp(left_branch->name, right_branch->name);
}

/**
 * 枚举远端仓库分支
 *
 * @param repo_url 仓库URL
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @return 分支枚举结果
 */
BranchListResult branch_lister_list(const char* repo_url,
                                    const char* credential_type,
                                    const char* credential_key) {
    BranchContext context;
    BranchListResult result;
    DiffCredential credential;
    git_remote_callbacks callbacks = GIT_REMOTE_CALLBACKS_INIT;
    const git_remote_head** heads = NULL;
    size_t head_count = 0;
    const char* default_ref = NULL;
    const char* default_name = NULL;
    int rc;

    // ---------- 参数校验 ----------
    if (repo_url == NULL || repo_url[0] == '\0') {
        return branch_make_error(ENGINE_BAD_REQUEST, ATP_ENGINE_MSG_REPO_URL_REQUIRED);
    }

    memset(&context, 0, sizeof(context));
    result = branch_make_error(ENGINE_INTERNAL_ERROR, "分支枚举未完成");

    credential.type = credential_type;
    credential.key = credential_key;

    rc = git_libgit2_init();
    if (rc < 0) {
        return branch_make_error(ENGINE_INTERNAL_ERROR, "libgit2 初始化失败");
    }
    context.libgit2_ready = 1;

    // ---------- 建立匿名远端 ----------
    rc = git_remote_create_detached(&context.remote, repo_url);
    if (rc != 0) {
        result = branch_make_error(ENGINE_INTERNAL_ERROR, git_set_error(
            "远端创建失败：%s", git_last_error_detail()));
        goto cleanup;
    }

    callbacks.credentials = diff_credentials_cb;
    callbacks.payload = &credential;

    rc = git_remote_connect(context.remote, GIT_DIRECTION_FETCH, &callbacks, NULL, NULL);
    if (rc != 0) {
        const git_error* error = git_error_last();
        const int error_class = (error != NULL) ? error->klass : GIT_ERROR_NONE;
        const char* detail = git_last_error_detail();
        const int code = git_error_map_clone(rc, error_class, detail);

        if (code == ENGINE_UNAUTHORIZED) {
            result = branch_make_error(ENGINE_UNAUTHORIZED, git_set_error(
                ATP_ENGINE_MSG_REPO_AUTH_FAILED_FORMAT, detail));
        } else {
            result = branch_make_error(ENGINE_BAD_GATEWAY, git_set_error(
                ATP_ENGINE_MSG_REPO_UNREACHABLE_FORMAT, detail));
        }
        goto cleanup;
    }

    // ---------- 读取远端引用 ----------
    rc = git_remote_ls(&heads, &head_count, context.remote);
    if (rc != 0) {
        result = branch_make_error(ENGINE_INTERNAL_ERROR, git_set_error(
            "远端引用读取失败：%s", git_last_error_detail()));
        goto cleanup;
    }

    // 第一遍：找到 HEAD 的符号引用目标作为默认分支
    for (size_t index = 0; index < head_count; ++index) {
        const git_remote_head* head = heads[index];

        if (head != NULL && head->name != NULL && strcmp(head->name, "HEAD") == 0 &&
            head->symref_target != NULL) {
            default_ref = head->symref_target;
            break;
        }
    }
    if (default_ref != NULL &&
        strncmp(default_ref, BRANCH_REF_PREFIX, BRANCH_REF_PREFIX_LENGTH) == 0) {
        default_name = default_ref + BRANCH_REF_PREFIX_LENGTH;
    }

    // 第二遍：收集 refs/heads/ 下的分支
    for (size_t index = 0; index < head_count; ++index) {
        const git_remote_head* head = heads[index];
        const char* name;

        if (head == NULL || head->name == NULL) {
            continue;
        }
        if (strncmp(head->name, BRANCH_REF_PREFIX, BRANCH_REF_PREFIX_LENGTH) != 0) {
            continue;
        }

        name = head->name + BRANCH_REF_PREFIX_LENGTH;
        if (name[0] == '\0') {
            continue;
        }
        if (branch_context_add(&context, name) != 0) {
            result = branch_make_error(ENGINE_INTERNAL_ERROR, "分支列表内存不足");
            goto cleanup;
        }
    }

    if (default_name != NULL) {
        for (int index = 0; index < context.count; ++index) {
            if (strcmp(context.branches[index].name, default_name) == 0) {
                context.branches[index].is_default = 1;
                break;
            }
        }
    }

    if (context.count > 1) {
        qsort(context.branches, (size_t)context.count, sizeof(BranchInfo), branch_compare);
    }

    // ---------- 移交结果所有权 ----------
    result.code = ENGINE_OK;
    result.message = context.count == 0 ? ATP_BRANCH_EMPTY_MESSAGE : ATP_BRANCH_SUCCESS_MESSAGE;
    result.branches = context.branches;
    result.branch_count = context.count;
    context.branches = NULL;
    context.count = 0;
    context.capacity = 0;

cleanup:
    branch_context_release(&context);
    return result;
}

#else /* !ATP_HAVE_LIBGIT2 */

/**
 * 枚举远端仓库分支（未启用 libgit2）
 *
 * @param repo_url 仓库URL
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @return 501 结果
 */
BranchListResult branch_lister_list(const char* repo_url,
                                    const char* credential_type,
                                    const char* credential_key) {
    BranchListResult result;

    (void)repo_url;
    (void)credential_type;
    (void)credential_key;

    result.code = ENGINE_NOT_IMPLEMENTED;
    result.message = "分支枚举不可用：未启用 libgit2";
    result.branches = NULL;
    result.branch_count = 0;

    return result;
}

#endif /* ATP_HAVE_LIBGIT2 */
