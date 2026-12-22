/**
 * @file repo_cache.c
 * 仓库克隆缓存编排实现
 * <p>
 * 克隆到独立临时目录后原子改名入缓存，避免并发请求互相覆盖；
 * 命中缓存后按 TTL 做一次增量拉取，拉取失败时保留旧引用继续服务。
 * 路径与标记细节由 repo_cache_path 负责，本文件只编排仓库句柄生命周期。
 * </p>
 *
 * @Author ByDWL
 */

#include "repo_cache.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <stdio.h>
#include <string.h>

#include <git2.h>

#include "common/fs/engine_temp_dir.h"
#include "git/cache/repo_cache_path.h"
#include "git/git_credentials.h"

#if defined(_WIN32)

#include <windows.h>

/** 进程内缓存锁（仅保护改名与拉取，克隆在锁外执行） */
static SRWLOCK g_repo_cache_lock = SRWLOCK_INIT;
#define REPO_CACHE_LOCK() AcquireSRWLockExclusive(&g_repo_cache_lock)
#define REPO_CACHE_UNLOCK() ReleaseSRWLockExclusive(&g_repo_cache_lock)

#else

#include <pthread.h>

/** 进程内缓存锁（仅保护改名与拉取，克隆在锁外执行） */
static pthread_mutex_t g_repo_cache_lock = PTHREAD_MUTEX_INITIALIZER;
#define REPO_CACHE_LOCK() pthread_mutex_lock(&g_repo_cache_lock)
#define REPO_CACHE_UNLOCK() pthread_mutex_unlock(&g_repo_cache_lock)

#endif

/**
 * 克隆仓库到指定目录
 *
 * @param repo_url 仓库地址
 * @param destination 目标目录
 * @param credential 凭证
 * @param out_repository 输出仓库句柄
 * @return 0 成功，-1 失败
 */
static int repo_cache_clone(const char* repo_url, const char* destination,
                            GitCredential* credential,
                            git_repository** out_repository) {
    git_clone_options options = GIT_CLONE_OPTIONS_INIT;

    options.bare = 1;
    options.checkout_opts.checkout_strategy = GIT_CHECKOUT_NONE;
    options.fetch_opts.callbacks.credentials = git_credentials_cb;
    options.fetch_opts.callbacks.payload = credential;

    return git_clone(out_repository, repo_url, destination, &options) == 0 ? 0 : -1;
}

/**
 * 增量拉取缓存仓库的 origin
 * 拉取失败时保留旧引用继续服务，避免远端抖动导致分析整体失败。
 *
 * @param repo 仓库句柄
 * @param credential 凭证
 * @return 0 拉取成功，-1 失败
 */
static int repo_cache_fetch(git_repository* repo, GitCredential* credential) {
    git_remote* remote = NULL;
    git_fetch_options options = GIT_FETCH_OPTIONS_INIT;
    int result;

    if (git_remote_lookup(&remote, repo, "origin") != 0) {
        return -1;
    }
    options.callbacks.credentials = git_credentials_cb;
    options.callbacks.payload = credential;
    result = git_remote_fetch(remote, NULL, &options, NULL);
    git_remote_free(remote);
    return result == 0 ? 0 : -1;
}

/**
 * 打开缓存目录中的仓库并按 TTL 决定是否拉取
 *
 * @param cache_path 缓存目录
 * @param credential 凭证
 * @param out_repository 输出仓库句柄
 * @return 0 成功，-1 目录不可用
 */
static int repo_cache_open_existing(const char* cache_path,
                                    GitCredential* credential,
                                    git_repository** out_repository) {
    git_repository* repo = NULL;

    if (git_repository_open_bare(&repo, cache_path) != 0) {
        return -1;
    }
    if (!repo_cache_marker_fresh(cache_path, repo_cache_ttl_seconds())) {
        // 同进程内串行拉取，避免并发写 refs
        REPO_CACHE_LOCK();
        (void)repo_cache_fetch(repo, credential);
        REPO_CACHE_UNLOCK();
        // 拉取失败同样刷新标记，避免每个请求都重复尝试弱网远端
        repo_cache_touch_marker(cache_path);
    }
    *out_repository = repo;
    return 0;
}

/**
 * 填充仓库打开结果
 *
 * @param cache_path 仓库目录
 * @param repository 仓库句柄
 * @param cached 是否使用缓存目录
 * @param cloned 是否执行克隆
 * @param started_at 开始时间戳
 * @param result 输出结果
 */
static void repo_cache_fill_result(const char* cache_path, git_repository* repository,
                                   int cached, int cloned, long long started_at,
                                   RepoCacheResult* result) {
    const size_t length = strlen(cache_path);

    memcpy(result->path, cache_path, length + 1U);
    result->repository = repository;
    result->cached = cached;
    result->cloned = cloned;
    result->elapsed_ms = repo_cache_now_ms() - started_at;
}

/**
 * 输出缓存命中或克隆日志
 *
 * @param label 事件标签
 * @param repo_id 仓库 ID
 * @param result 结果
 */
static void repo_cache_log_result(const char* label, long long repo_id,
                                  const RepoCacheResult* result) {
    fprintf(stderr,
            "[atp-engine] repo_cache %s repo_id=%lld elapsed=%lldms path=%s\n",
            label, repo_id, result->elapsed_ms, result->path);
}

/**
 * 尝试命中已有缓存目录
 *
 * @param cache_path 缓存目录
 * @param credential 凭证
 * @param repo_id 仓库 ID
 * @param started_at 开始时间戳
 * @param result 输出结果
 * @return 1 命中，0 未命中或缓存损坏
 */
static int repo_cache_try_hit(const char* cache_path, GitCredential* credential,
                              long long repo_id, long long started_at,
                              RepoCacheResult* result) {
    git_repository* repository = NULL;

    if (!repo_cache_directory_exists(cache_path)) {
        return 0;
    }
    if (repo_cache_open_existing(cache_path, credential, &repository) == 0) {
        repo_cache_fill_result(cache_path, repository, 1, 0, started_at, result);
        repo_cache_log_result("命中", repo_id, result);
        return 1;
    }
    // 缓存目录损坏（被外部破坏或权限异常）时清理后按未命中处理
    REPO_CACHE_LOCK();
    (void)engine_temp_dir_remove(cache_path);
    REPO_CACHE_UNLOCK();
    return 0;
}

/**
 * 未启用缓存或路径计算失败时使用请求独占临时目录
 *
 * @param repo_url 仓库地址
 * @param repo_id 仓库 ID
 * @param credential 凭证
 * @param started_at 开始时间戳
 * @param result 输出结果
 * @return 0 成功，-1 失败
 */
static int repo_cache_open_uncached(const char* repo_url, long long repo_id,
                                    GitCredential* credential, long long started_at,
                                    RepoCacheResult* result) {
    char temp_path[REPO_CACHE_PATH_SIZE];

    if (engine_temp_dir_create(temp_path, sizeof(temp_path), repo_id) != 0) {
        return -1;
    }
    if (repo_cache_clone(repo_url, temp_path, credential, &result->repository) != 0) {
        (void)engine_temp_dir_remove(temp_path);
        return -1;
    }
    repo_cache_fill_result(temp_path, result->repository, 0, 1, started_at, result);
    return 0;
}

/**
 * 从缓存路径提取父目录
 *
 * @param cache_path 缓存目录路径
 * @param cache_root 输出父目录
 * @param size 缓冲区大小
 * @return 0 成功，-1 失败
 */
static int repo_cache_derive_root(const char* cache_path, char* cache_root, size_t size) {
    const char* slash = strrchr(cache_path, '/');
    size_t length;

    if (slash == NULL) {
        return -1;
    }
    length = (size_t)(slash - cache_path);
    if (length >= size) {
        return -1;
    }
    memcpy(cache_root, cache_path, length);
    cache_root[length] = '\0';
    return 0;
}

/**
 * 克隆到缓存根目录下的临时目录并原子落入缓存
 *
 * @param repo_url 仓库地址
 * @param cache_path 缓存目标目录
 * @param repo_id 仓库 ID
 * @param credential 凭证
 * @return 0 成功，-1 失败
 */
static int repo_cache_install_clone(const char* repo_url, const char* cache_path,
                                    long long repo_id, GitCredential* credential) {
    char cache_root[REPO_CACHE_PATH_SIZE];
    char temp_path[REPO_CACHE_PATH_SIZE];
    git_repository* cloned_repository = NULL;

    if (repo_cache_derive_root(cache_path, cache_root, sizeof(cache_root)) != 0 ||
        engine_temp_dir_create_in(cache_root, temp_path, sizeof(temp_path), repo_id) != 0) {
        return -1;
    }
    if (repo_cache_clone(repo_url, temp_path, credential, &cloned_repository) != 0) {
        (void)engine_temp_dir_remove(temp_path);
        return -1;
    }
    git_repository_free(cloned_repository);

    REPO_CACHE_LOCK();
    if (repo_cache_directory_exists(cache_path)) {
        // 其他线程已完成克隆，丢弃本次结果
        (void)engine_temp_dir_remove(temp_path);
    } else if (repo_cache_rename(temp_path, cache_path) != 0) {
        // 其他进程抢先落位，保留对方缓存
        (void)engine_temp_dir_remove(temp_path);
    }
    REPO_CACHE_UNLOCK();
    return 0;
}

/**
 * 打开刚落入缓存的仓库并填充结果
 *
 * @param cache_path 缓存目录
 * @param repo_id 仓库 ID
 * @param started_at 开始时间戳
 * @param result 输出结果
 * @return 0 成功，-1 失败
 */
static int repo_cache_finish_clone(const char* cache_path, long long repo_id,
                                   long long started_at, RepoCacheResult* result) {
    git_repository* repository = NULL;

    if (git_repository_open_bare(&repository, cache_path) != 0) {
        // 缓存目录不可用（例如被外部破坏）时清理并失败，交由上层返回 502
        (void)engine_temp_dir_remove(cache_path);
        return -1;
    }
    repo_cache_touch_marker(cache_path);
    repo_cache_fill_result(cache_path, repository, 1, 1, started_at, result);
    repo_cache_log_result("克隆", repo_id, result);
    return 0;
}

/**
 * 打开仓库：命中缓存时增量拉取，未命中时克隆并落入缓存
 *
 * @param repo_url 仓库地址
 * @param credential_type 凭证类型
 * @param credential_key 凭证内容
 * @param repo_id 仓库 ID
 * @param out 输出结果
 * @return 0 成功，-1 失败
 */
int repo_cache_open(const char* repo_url, const char* credential_type,
                    const char* credential_key, long long repo_id,
                    RepoCacheResult* out) {
    RepoCacheResult result;
    GitCredential credential;
    char cache_path[REPO_CACHE_PATH_SIZE];
    const long long started_at = repo_cache_now_ms();

    if (out == NULL) {
        return -1;
    }
    memset(&result, 0, sizeof(result));
    memset(&credential, 0, sizeof(credential));
    credential.type = credential_type;
    credential.key = credential_key;

    // 未启用缓存或路径计算失败时退化为请求独占临时目录
    if (!repo_cache_enabled() ||
        repo_cache_path(repo_url, credential_type, credential_key,
                        cache_path, sizeof(cache_path)) != 0) {
        if (repo_cache_open_uncached(repo_url, repo_id, &credential, started_at, &result) != 0) {
            return -1;
        }
        *out = result;
        return 0;
    }
    if (repo_cache_try_hit(cache_path, &credential, repo_id, started_at, &result) != 0) {
        *out = result;
        return 0;
    }
    if (repo_cache_install_clone(repo_url, cache_path, repo_id, &credential) != 0 ||
        repo_cache_finish_clone(cache_path, repo_id, started_at, &result) != 0) {
        return -1;
    }
    *out = result;
    return 0;
}

/**
 * 关闭仓库句柄；缓存目录由后续请求复用，不在此删除
 *
 * @param result 打开结果
 */
void repo_cache_close(RepoCacheResult* result) {
    if (result == NULL) {
        return;
    }
    // 缓存目录归后续请求复用；只有未启用缓存时才删除独占临时目录
    if (!result->cached && result->path[0] != '\0') {
        (void)engine_temp_dir_remove(result->path);
    }
    git_repository_free(result->repository);
    result->repository = NULL;
    result->path[0] = '\0';
}

#else
/** 未启用 libgit2 时占位，避免空翻译单元告警 */
typedef int repo_cache_not_built;
#endif /* ATP_HAVE_LIBGIT2 */
