/**
 * @file branch_lister.c
 * 远端分支枚举模块入口
 * <p>
 * 只负责参数校验、调用远端读取与收集器排序、组装对外结果；
 * libgit2 交互与数组管理分别下沉到 remote 与 collector 子模块。
 * </p>
 *
 * @Author ByDWL
 */

#include "branch_lister.h"

#include <string.h>

#include "common/engine_messages.h"
#include "common/engine_status.h"

#if defined(ATP_HAVE_LIBGIT2)

#include "branch/collector/branch_collector.h"
#include "branch/remote/branch_remote.h"

/** 成功消息（静态字符串） */
static const char ATP_BRANCH_SUCCESS_MESSAGE[] = "已通过 libgit2 枚举远端分支";

/** 空结果消息（静态字符串） */
static const char ATP_BRANCH_EMPTY_MESSAGE[] = "远端没有可用分支";

/**
 * 构造分支枚举结果
 *
 * @param code 错误码
 * @param message 静态或线程局部消息
 * @param branches 分支数组
 * @param count 分支数量
 * @return 分支枚举结果
 */
static BranchListResult branch_make_result(int code, const char* message,
                                           BranchInfo* branches, int count) {
    BranchListResult result;

    result.code = code;
    result.message = message;
    result.branches = branches;
    result.branch_count = count;
    return result;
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
    BranchCollector collector;
    BranchInfo* branches = NULL;
    int branch_count = 0;
    int error_code = ENGINE_INTERNAL_ERROR;
    const char* error_message = "分支枚举未完成";

    if (repo_url == NULL || repo_url[0] == '\0') {
        return branch_make_result(ENGINE_BAD_REQUEST, ATP_ENGINE_MSG_REPO_URL_REQUIRED,
                                  NULL, 0);
    }
    branch_collector_init(&collector);
    if (branch_remote_enumerate(repo_url, credential_type, credential_key,
                                &collector, &error_code, &error_message) != 0) {
        branch_collector_release(&collector);
        return branch_make_result(error_code, error_message, NULL, 0);
    }
    branch_collector_sort(&collector);
    branch_collector_take(&collector, &branches, &branch_count);
    return branch_make_result(ENGINE_OK,
                              branch_count == 0 ? ATP_BRANCH_EMPTY_MESSAGE
                                                : ATP_BRANCH_SUCCESS_MESSAGE,
                              branches, branch_count);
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
