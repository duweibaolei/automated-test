/**
 * @file branch_remote.c
 * 远端分支读取实现
 * <p>
 * 只负责 libgit2 远端连接、引用读取与本地收集器填充，不构造对外结果；
 * 凭证回调与错误映射复用 git 模块。
 * </p>
 *
 * @Author ByDWL
 */

#include "branch/remote/branch_remote.h"

#include <stddef.h>

#if defined(ATP_HAVE_LIBGIT2)

#include <string.h>

#include <git2.h>

#include "common/engine_constants.h"
#include "common/engine_messages.h"
#include "common/engine_status.h"
#include "git/git_credentials.h"
#include "git/git_error.h"

/**
 * 查找 HEAD 符号引用指向的默认分支名
 *
 * @param heads 远端引用数组
 * @param head_count 引用数量
 * @return 默认分支名（不含 refs/heads/），无则返回 NULL
 */
static const char* branch_remote_find_default(const git_remote_head** heads,
                                              size_t head_count) {
    size_t index;
    const char* default_ref = NULL;

    for (index = 0; index < head_count; ++index) {
        const git_remote_head* head = heads[index];

        if (head != NULL && head->name != NULL &&
            strcmp(head->name, ATP_GIT_REF_HEAD) == 0 &&
            head->symref_target != NULL) {
            default_ref = head->symref_target;
            break;
        }
    }
    if (default_ref == NULL ||
        strncmp(default_ref, ATP_GIT_REF_HEADS_PREFIX,
                ATP_GIT_REF_HEADS_PREFIX_LENGTH) != 0) {
        return NULL;
    }
    return default_ref + ATP_GIT_REF_HEADS_PREFIX_LENGTH;
}

/**
 * 收集 refs/heads/ 下的分支
 *
 * @param heads 远端引用数组
 * @param head_count 引用数量
 * @param collector 收集器
 * @return 0 成功，-1 内存不足
 */
static int branch_remote_collect_heads(const git_remote_head** heads,
                                       size_t head_count,
                                       BranchCollector* collector) {
    size_t index;

    for (index = 0; index < head_count; ++index) {
        const git_remote_head* head = heads[index];
        const char* name;

        if (head == NULL || head->name == NULL ||
            strncmp(head->name, ATP_GIT_REF_HEADS_PREFIX,
                    ATP_GIT_REF_HEADS_PREFIX_LENGTH) != 0) {
            continue;
        }
        name = head->name + ATP_GIT_REF_HEADS_PREFIX_LENGTH;
        if (name[0] == '\0') {
            continue;
        }
        if (branch_collector_add(collector, name) != 0) {
            return -1;
        }
    }
    return 0;
}

/**
 * 读取远端引用并解析默认分支
 *
 * @param remote 远端句柄
 * @param collector 收集器
 * @param out_code 输出错误码
 * @param out_message 输出错误消息
 * @return 0 成功，-1 失败
 */
static int branch_remote_read(git_remote* remote,
                              BranchCollector* collector,
                              int* out_code,
                              const char** out_message) {
    const git_remote_head** heads = NULL;
    size_t head_count = 0;
    const char* default_name;

    if (git_remote_ls(&heads, &head_count, remote) != 0) {
        *out_code = ENGINE_INTERNAL_ERROR;
        *out_message = git_set_error("远端引用读取失败：%s", git_last_error_detail());
        return -1;
    }
    default_name = branch_remote_find_default(heads, head_count);
    if (branch_remote_collect_heads(heads, head_count, collector) != 0) {
        *out_code = ENGINE_INTERNAL_ERROR;
        *out_message = "分支列表内存不足";
        return -1;
    }
    branch_collector_mark_default(collector, default_name);
    return 0;
}

/**
 * 建立连接并读取远端分支
 *
 * @param repo_url 仓库 URL
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param collector 收集器
 * @param out_code 输出错误码
 * @param out_message 输出错误消息
 * @return 0 成功，-1 失败
 */
static int branch_remote_connect_and_read(const char* repo_url,
                                          const char* credential_type,
                                          const char* credential_key,
                                          BranchCollector* collector,
                                          int* out_code,
                                          const char** out_message) {
    GitCredential credential;
    git_remote_callbacks callbacks = GIT_REMOTE_CALLBACKS_INIT;
    git_remote* remote = NULL;
    int rc;

    credential.type = credential_type;
    credential.key = credential_key;
    rc = git_remote_create_detached(&remote, repo_url);
    if (rc != 0) {
        *out_code = ENGINE_INTERNAL_ERROR;
        *out_message = git_set_error("远端创建失败：%s", git_last_error_detail());
        return -1;
    }
    callbacks.credentials = git_credentials_cb;
    callbacks.payload = &credential;
    rc = git_remote_connect(remote, GIT_DIRECTION_FETCH, &callbacks, NULL, NULL);
    if (rc != 0) {
        // 认证失败与网络不可达统一由 git 模块映射并掩码 URL 凭据
        *out_code = git_last_repository_access_error(out_message);
        git_remote_free(remote);
        return -1;
    }
    rc = branch_remote_read(remote, collector, out_code, out_message);
    git_remote_free(remote);
    return rc;
}

/**
 * 通过 libgit2 匿名连接枚举远端分支
 *
 * @param repo_url 仓库 URL
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param collector 分支收集器
 * @param out_code 输出错误码
 * @param out_message 输出错误消息
 * @return 0 成功，-1 失败
 */
int branch_remote_enumerate(const char* repo_url,
                            const char* credential_type,
                            const char* credential_key,
                            BranchCollector* collector,
                            int* out_code,
                            const char** out_message) {
    int rc;

    if (git_libgit2_init() < 0) {
        *out_code = ENGINE_INTERNAL_ERROR;
        *out_message = "libgit2 初始化失败";
        return -1;
    }
    rc = branch_remote_connect_and_read(repo_url, credential_type, credential_key,
                                        collector, out_code, out_message);
    git_libgit2_shutdown();
    return rc;
}

#else /* !ATP_HAVE_LIBGIT2 */

/**
 * 通过 libgit2 枚举远端分支（降级实现）
 *
 * @param repo_url 仓库 URL
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param collector 分支收集器
 * @param out_code 输出错误码
 * @param out_message 输出错误消息
 * @return 固定返回 -1
 */
int branch_remote_enumerate(const char* repo_url,
                            const char* credential_type,
                            const char* credential_key,
                            BranchCollector* collector,
                            int* out_code,
                            const char** out_message) {
    (void)repo_url;
    (void)credential_type;
    (void)credential_key;
    (void)collector;
    if (out_code != NULL) {
        *out_code = 501;
    }
    if (out_message != NULL) {
        *out_message = "分支枚举不可用：未启用 libgit2";
    }
    return -1;
}

#endif /* ATP_HAVE_LIBGIT2 */
