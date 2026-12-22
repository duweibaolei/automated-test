/**
 * @file impact_repo_stub.c
 * 影响分析仓库访问的 libgit2 降级实现
 * <p>
 * 仅在未启用 libgit2 时提供占位符号，错误返回口径与真实实现一致。
 * </p>
 *
 * @Author ByDWL
 */

#if !defined(ATP_HAVE_LIBGIT2)

#include "impact_repo.h"

#include "common/engine_messages.h"
#include "common/engine_status.h"

/** 降级仓库句柄占位结构 */
struct ImpactRepo {
    int unused;
};

/**
 * 打开仓库（降级实现）
 *
 * @param repo_url 仓库地址
 * @param branch 分支名称
 * @param end_commit 结束提交
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param repo_id 仓库 ID
 * @param out 输出句柄
 * @param out_code 输出错误码
 * @param out_message 输出错误消息
 * @return 固定返回 -1
 */
int impact_repo_open(const char* repo_url, const char* branch, const char* end_commit,
                     const char* credential_type, const char* credential_key, long long repo_id,
                     ImpactRepo** out, int* out_code, const char** out_message) {
    (void)repo_url;
    (void)branch;
    (void)end_commit;
    (void)credential_type;
    (void)credential_key;
    (void)repo_id;
    if (out != NULL) {
        *out = NULL;
    }
    if (out_code != NULL) {
        *out_code = ENGINE_NOT_IMPLEMENTED;
    }
    if (out_message != NULL) {
        *out_message = ATP_ENGINE_MSG_LIBGIT2_NOT_COMPILED;
    }
    return -1;
}

/**
 * 关闭仓库（降级实现）
 *
 * @param repo 仓库句柄
 */
void impact_repo_close(ImpactRepo* repo) {
    (void)repo;
}

/**
 * 读取路径索引（降级实现）
 *
 * @param repo 仓库句柄
 * @return NULL
 */
const ImpactPathIndex* impact_repo_paths(const ImpactRepo* repo) {
    (void)repo;
    return NULL;
}

/**
 * 判断锚点回退（降级实现）
 *
 * @param repo 仓库句柄
 * @return 固定 0
 */
int impact_repo_anchor_fallback(const ImpactRepo* repo) {
    (void)repo;
    return 0;
}

/**
 * 读取实际修订（降级实现）
 *
 * @param repo 仓库句柄
 * @return 空串
 */
const char* impact_repo_resolved_revision(const ImpactRepo* repo) {
    (void)repo;
    return "";
}

/**
 * 读取文件内容（降级实现）
 *
 * @param repo 仓库句柄
 * @param path 文件路径
 * @param out_content 输出内容
 * @param out_size 输出大小
 * @return 固定返回 -1
 */
int impact_repo_read_file(ImpactRepo* repo, const char* path, char** out_content,
                          size_t* out_size) {
    (void)repo;
    (void)path;
    if (out_content != NULL) {
        *out_content = NULL;
    }
    if (out_size != NULL) {
        *out_size = 0U;
    }
    return -1;
}

#else
/** 启用 libgit2 时本文件参与编译但不提供符号，避免空翻译单元告警 */
typedef int impact_repo_stub_not_built;
#endif /* !ATP_HAVE_LIBGIT2 */
