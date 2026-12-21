/**
 * @file impact_repo.c
 * 影响分析仓库访问实现
 * <p>
 * 克隆为 bare 仓库，直接从分支树读取 blob，不做工作区检出。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_repo.h"

#include "common/engine_status.h"
#include "common/engine_messages.h"
#include "common/engine_constants.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include <git2.h>

#include "../diff/diff_temp_dir.h"
#include "common/string/engine_string.h"
#include "git/git_error.h"
#include "git/repo_cache.h"
#include "impact_constants.h"
#include "impact_error.h"
#include "impact_internal.h"
#include "impact_repo_scan.h"

/**
 * 仓库结构
 */
struct ImpactRepo {
    git_repository* repository;         /**< 仓库 */
    git_tree* tree;                     /**< 分支树 */
    ImpactPathIndex paths;              /**< 支持的文件路径 */
    char temp_path[DIFF_TEMP_PATH_SIZE];/**< 临时目录 */
    int has_temp_path;                  /**< 是否已创建临时目录 */
    int libgit2_ready;                  /**< 是否已初始化 libgit2 */
    char resolved_revision[ATP_BUFFER_SIZE_REVISION];  /**< 实际解析到的修订 */
    int anchor_fallback;                /**< end_commit 未命中而回退 */
};

/**
 * 解析修订为树对象
 *
 * @param repository 仓库
 * @param branch 分支名称
 * @param end_commit 优先修订（可为 NULL）
 * @param out_tree 输出树
 * @return 0 成功，-1 失败
 */
static int resolve_branch_tree(git_repository* repository, const char* branch,
                               const char* end_commit, git_tree** out_tree,
                               char* resolved_revision, size_t resolved_size,
                               int* out_anchor_fallback) {
    char candidate[ATP_BUFFER_SIZE_SMALL];
    int attempt;

    if (resolved_revision != NULL && resolved_size > 0U) {
        resolved_revision[0] = '\0';
    }
    if (out_anchor_fallback != NULL) {
        *out_anchor_fallback = 0;
    }

    for (attempt = 0; attempt < IMPACT_MAX_REVISION_ATTEMPTS; ++attempt) {
        const char* revision = NULL;
        git_object* object = NULL;

        if (attempt == 0 && end_commit != NULL && end_commit[0] != '\0') {
            // 结束提交优先，保证行号与解析的版本一致
            revision = end_commit;
        } else if (attempt == 1 && branch != NULL && branch[0] != '\0') {
            (void)snprintf(candidate, sizeof(candidate), ATP_GIT_REF_REMOTE_ORIGIN_FMT, branch);
            revision = candidate;
        } else if (attempt == 2 && branch != NULL && branch[0] != '\0') {
            revision = branch;
        } else if (attempt == 3) {
            revision = ATP_GIT_REF_HEAD;
        }

        if (revision == NULL) {
            continue;
        }
        if (git_revparse_single(&object, repository, revision) != 0) {
            continue;
        }
        if (resolved_revision != NULL && resolved_size > 0U) {
            (void)snprintf(resolved_revision, resolved_size, "%s", revision);
        }
        // 锚点不一致只在「提供了 end_commit 但没能解析到」时标记
        if (out_anchor_fallback != NULL && attempt != 0 && end_commit != NULL &&
            end_commit[0] != '\0') {
            *out_anchor_fallback = 1;
        }
        {
            git_object* peeled = NULL;

            if (git_object_peel(&peeled, object, GIT_OBJECT_TREE) == 0) {
                *out_tree = (git_tree*)peeled;
                git_object_free(object);
                return 0;
            }
        }
        git_object_free(object);
    }

    return -1;
}

/**
 * 打开仓库并枚举支持的文件
 *
 * @param repo_url 仓库地址
 * @param branch 分支名称
 * @param end_commit 结束提交（可为 NULL）
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param repo_id 仓库 ID
 * @param out 输出句柄
 * @param out_code 输出错误码
 * @param out_message 输出错误消息
 * @return 0 成功，非 0 失败
 */
int impact_repo_open(const char* repo_url, const char* branch, const char* end_commit,
                     const char* credential_type, const char* credential_key, long long repo_id,
                     ImpactRepo** out, int* out_code, const char** out_message) {
    ImpactRepo* repo;
    RepoCacheResult repo_session;
    int rc;

    if (out == NULL || out_code == NULL || out_message == NULL) {
        return -1;
    }
    *out = NULL;
    *out_code = ENGINE_INTERNAL_ERROR;
    *out_message = "影响分析仓库打开失败";
    memset(&repo_session, 0, sizeof(repo_session));

    if (repo_url == NULL || repo_url[0] == '\0') {
        *out_code = ENGINE_BAD_REQUEST;
        *out_message = ATP_ENGINE_MSG_REPO_URL_REQUIRED;
        return -1;
    }

    repo = (ImpactRepo*)calloc(1U, sizeof(ImpactRepo));
    if (repo == NULL) {
        *out_code = ENGINE_INTERNAL_ERROR;
        *out_message = "内存不足";
        return -1;
    }
    impact_path_index_init(&repo->paths);

    rc = git_libgit2_init();
    if (rc < 0) {
        free(repo);
        *out_code = ENGINE_INTERNAL_ERROR;
        *out_message = "libgit2 初始化失败";
        return -1;
    }
    repo->libgit2_ready = 1;

    // 与 diff 共享同一仓库缓存：命中时不再完整克隆
    if (repo_cache_open(repo_url, credential_type, credential_key, repo_id,
                        &repo_session) != 0) {
        const char* detail = impact_last_git_error();
        // 错误分类统一走 git 模块：优先返回码与类别，文案匹配仅作兜底
        const git_error* error = git_error_last();
        const int error_class = (error != NULL) ? error->klass : GIT_ERROR_NONE;
        const int code = git_error_map_clone(-1, error_class, detail);
        char masked_detail[ATP_URL_MASK_BUFFER_SIZE];
        // 错误文案可能带 user:token@ 形式的克隆地址，返回前统一掩码
        const char* safe_detail =
            atp_mask_url_credentials(detail, masked_detail, sizeof(masked_detail));
        const char* message = (code == ENGINE_UNAUTHORIZED)
                                  ? impact_set_error(
                                        ATP_ENGINE_MSG_REPO_AUTH_FAILED_FORMAT,
                                        safe_detail)
                                  : impact_set_error(ATP_ENGINE_MSG_REPO_UNREACHABLE_FORMAT,
                                                     safe_detail);

        impact_repo_close(repo);
        *out_code = code;
        *out_message = message;
        return -1;
    }

    repo->repository = repo_session.repository;
    memcpy(repo->temp_path, repo_session.path, sizeof(repo->temp_path));
    repo->has_temp_path = repo_session.cached ? 0 : 1;

    if (resolve_branch_tree(repo->repository, branch, end_commit, &repo->tree,
                            repo->resolved_revision, sizeof(repo->resolved_revision),
                            &repo->anchor_fallback) != 0) {
        const char* message = impact_set_error(
            "分支或修订不存在：%s",
            (end_commit != NULL && end_commit[0] != '\0')
                ? end_commit
                : ((branch != NULL && branch[0] != '\0') ? branch : ATP_GIT_REF_HEAD));

        impact_repo_close(repo);
        *out_code = ENGINE_NOT_FOUND;
        *out_message = message;
        return -1;
    }

    impact_repo_collect_tree_paths(repo->tree, &repo->paths);
    impact_path_index_sort(&repo->paths);

    *out = repo;
    *out_code = ENGINE_OK;
    *out_message = NULL;
    return 0;
}

/**
 * 关闭仓库
 *
 * @param repo 仓库句柄
 */
void impact_repo_close(ImpactRepo* repo) {
    if (repo == NULL) {
        return;
    }

    git_tree_free(repo->tree);
    git_repository_free(repo->repository);
    impact_path_index_release(&repo->paths);

    if (repo->has_temp_path) {
        // 影响分析同样需要暴露清理失败，避免残留仓库静默累积
        if (diff_temp_dir_remove(repo->temp_path) != 0) {
            fprintf(stderr, "[atp-engine] impact 临时目录清理失败，需人工处理\n");
        }
    }
    if (repo->libgit2_ready) {
        git_libgit2_shutdown();
    }

    free(repo);
}

/**
 * 读取文件路径索引
 *
 * @param repo 仓库句柄
 * @return 路径索引（内部存储）
 */
const ImpactPathIndex* impact_repo_paths(const ImpactRepo* repo) {
    return repo == NULL ? NULL : &repo->paths;
}

/**
 * 判断 end_commit 锚点是否回退
 *
 * @param repo 仓库句柄
 * @return 回退返回 1
 */
int impact_repo_anchor_fallback(const ImpactRepo* repo) {
    return repo == NULL ? 0 : repo->anchor_fallback;
}

/**
 * 读取实际解析到的修订
 *
 * @param repo 仓库句柄
 * @return 修订字符串，未知返回空串
 */
const char* impact_repo_resolved_revision(const ImpactRepo* repo) {
    return (repo == NULL || repo->resolved_revision[0] == '\0') ? "" : repo->resolved_revision;
}

/**
 * 按路径读取文件内容
 *
 * @param repo 仓库句柄
 * @param path 仓库相对路径
 * @param out_content 输出内容
 * @param out_size 输出大小
 * @return 0 成功，-1 失败
 */
int impact_repo_read_file(ImpactRepo* repo, const char* path, char** out_content,
                          size_t* out_size) {
    git_tree_entry* entry = NULL;
    git_blob* blob = NULL;
    const void* raw;
    git_object_size_t raw_size;
    char* content;

    if (out_content != NULL) {
        *out_content = NULL;
    }
    if (out_size != NULL) {
        *out_size = 0U;
    }
    if (repo == NULL || repo->tree == NULL || path == NULL || out_content == NULL ||
        out_size == NULL) {
        return -1;
    }

    if (git_tree_entry_bypath(&entry, repo->tree, path) != 0) {
        return -1;
    }
    if (git_blob_lookup(&blob, repo->repository, git_tree_entry_id(entry)) != 0) {
        git_tree_entry_free(entry);
        return -1;
    }

    raw_size = git_blob_rawsize(blob);
    if (raw_size <= 0 || (size_t)raw_size > IMPACT_MAX_FILE_BYTES) {
        git_blob_free(blob);
        git_tree_entry_free(entry);
        return -1;
    }
    if (git_blob_is_binary(blob)) {
        git_blob_free(blob);
        git_tree_entry_free(entry);
        return -1;
    }

    raw = git_blob_rawcontent(blob);
    content = (char*)malloc((size_t)raw_size + 1U);
    if (content == NULL) {
        git_blob_free(blob);
        git_tree_entry_free(entry);
        return -1;
    }
    memcpy(content, raw, (size_t)raw_size);
    content[(size_t)raw_size] = '\0';

    *out_content = content;
    *out_size = (size_t)raw_size;

    git_blob_free(blob);
    git_tree_entry_free(entry);
    return 0;
}

#else /* ATP_HAVE_LIBGIT2 */
struct ImpactRepo {
    int unused;
};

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

void impact_repo_close(ImpactRepo* repo) {
    (void)repo;
}

const ImpactPathIndex* impact_repo_paths(const ImpactRepo* repo) {
    (void)repo;
    return NULL;
}

int impact_repo_anchor_fallback(const ImpactRepo* repo) {
    (void)repo;
    return 0;
}

const char* impact_repo_resolved_revision(const ImpactRepo* repo) {
    (void)repo;
    return "";
}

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

#endif /* ATP_HAVE_LIBGIT2 */
