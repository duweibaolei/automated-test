/**
 * @file repo_cache.c
 * 仓库克隆缓存实现
 * <p>
 * 克隆到独立临时目录后原子改名入缓存，避免并发请求互相覆盖；
 * 命中缓存后按 TTL 做一次增量拉取，拉取失败时保留旧引用继续服务。
 * </p>
 *
 * @Author ByDWL
 */

#include "repo_cache.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>

#include <git2.h>
#include "common/engine_platform.h"

#include "git_credentials.h"

#if defined(_WIN32)

#include <direct.h>
#include <process.h>
#include <sys/stat.h>
#include <sys/types.h>
#include <windows.h>

/** 进程内缓存锁（仅保护改名与拉取，克隆在锁外执行） */
static SRWLOCK g_repo_cache_lock = SRWLOCK_INIT;
#define REPO_CACHE_LOCK() AcquireSRWLockExclusive(&g_repo_cache_lock)
#define REPO_CACHE_UNLOCK() ReleaseSRWLockExclusive(&g_repo_cache_lock)
#define REPO_CACHE_MKDIR(path) _mkdir(path)

#else

#include <pthread.h>
#include <sys/stat.h>
#include <sys/types.h>
#include <unistd.h>

/** 进程内缓存锁（仅保护改名与拉取，克隆在锁外执行） */
static pthread_mutex_t g_repo_cache_lock = PTHREAD_MUTEX_INITIALIZER;
#define REPO_CACHE_LOCK() pthread_mutex_lock(&g_repo_cache_lock)
#define REPO_CACHE_UNLOCK() pthread_mutex_unlock(&g_repo_cache_lock)
#define REPO_CACHE_MKDIR(path) mkdir(path, 0700)

#endif

/** 缓存目录名 */
#define REPO_CACHE_DIRECTORY_NAME "atp-engine-repo-cache"

/** 拉取时间标记文件名 */
#define REPO_CACHE_MARKER_NAME ".atp-cache-fetched-at"

/** 默认拉取间隔（秒） */
#define REPO_CACHE_DEFAULT_TTL_SECONDS 300

/** FNV-1a 64 位初始值 */
#define REPO_CACHE_FNV_OFFSET 14695981039346656037ULL

/** FNV-1a 64 位质数 */
#define REPO_CACHE_FNV_PRIME 1099511628211ULL

/**
 * 读取当前毫秒时间戳
 *
 * @return 毫秒时间戳
 */
static long long repo_cache_now_ms(void) {
    return (long long)time(NULL) * 1000LL;
}

/**
 * 追加字符串到哈希
 *
 * @param hash 当前哈希
 * @param text 文本
 * @return 新哈希
 */
static unsigned long long repo_cache_hash_text(unsigned long long hash, const char* text) {
    const unsigned char* cursor = (const unsigned char*)(text != NULL ? text : "");

    while (*cursor != '\0') {
        hash ^= (unsigned long long)(*cursor);
        hash *= REPO_CACHE_FNV_PRIME;
        cursor++;
    }
    return hash;
}

/**
 * 判断缓存开关是否启用
 *
 * @return 1 启用，0 关闭
 */
static int repo_cache_enabled(void) {
    const char* flag = getenv("ATP_ENGINE_REPO_CACHE");

    if (flag == NULL || flag[0] == '\0') {
        return 1;
    }
    if (strcmp(flag, "0") == 0 || strcmp(flag, "off") == 0 ||
        strcmp(flag, "false") == 0) {
        return 0;
    }
    return 1;
}

/**
 * 读取缓存刷新间隔
 *
 * @return 秒数
 */
static int repo_cache_ttl_seconds(void) {
    const char* value = getenv("ATP_ENGINE_REPO_CACHE_TTL_SECONDS");
    int ttl;

    if (value == NULL || value[0] == '\0') {
        return REPO_CACHE_DEFAULT_TTL_SECONDS;
    }
    ttl = atoi(value);
    return ttl > 0 ? ttl : REPO_CACHE_DEFAULT_TTL_SECONDS;
}

/**
 * 计算缓存目录路径
 *
 * @param repo_url 仓库地址
 * @param credential_type 凭证类型
 * @param credential_key 凭证内容
 * @param buffer 输出缓冲区
 * @param size 缓冲区大小
 * @return 0 成功，-1 失败
 */
static int repo_cache_path(const char* repo_url, const char* credential_type,
                           const char* credential_key, char* buffer, size_t size) {
    const char* root = getenv("ATP_ENGINE_REPO_CACHE_DIR");
    char base[REPO_CACHE_PATH_SIZE];
    unsigned long long hash = REPO_CACHE_FNV_OFFSET;
    int written;

    if (root == NULL || root[0] == '\0') {
        root = getenv(ATP_ENGINE_ENV_TMPDIR);
    }
    if (root == NULL || root[0] == '\0') {
        root = ATP_ENGINE_DEFAULT_TEMP_DIR;
    }
    written = snprintf(base, sizeof(base), "%s/%s", root, REPO_CACHE_DIRECTORY_NAME);
    if (written < 0 || (size_t)written >= sizeof(base)) {
        return -1;
    }
    // 缓存根目录只建一层；已存在时忽略返回值
    (void)REPO_CACHE_MKDIR(base);

    hash = repo_cache_hash_text(hash, repo_url);
    hash = repo_cache_hash_text(hash, "\n");
    hash = repo_cache_hash_text(hash, credential_type);
    hash = repo_cache_hash_text(hash, "\n");
    hash = repo_cache_hash_text(hash, credential_key);

    written = snprintf(buffer, size, "%s/repo-%016llx", base, hash);
    if (written < 0 || (size_t)written >= size) {
        return -1;
    }
    return 0;
}

/** 部分标准库实现未暴露 S_IFDIR，这里给出可移植兜底 */
#if !defined(S_IFDIR)
#define S_IFDIR 0040000
#endif

/**
 * 判断路径是否为已存在目录
 *
 * @param path 路径
 * @return 1 是，0 否
 */
static int repo_cache_directory_exists(const char* path) {
    struct stat status;

    return stat(path, &status) == 0 && (status.st_mode & S_IFDIR) != 0 ? 1 : 0;
}

/**
 * 原子改名：目标已存在时失败，由调用方改为复用已有缓存
 *
 * @param source 源路径
 * @param destination 目标路径
 * @return 0 成功，-1 失败
 */
static int repo_cache_rename(const char* source, const char* destination) {
#if defined(_WIN32)
    return MoveFileExA(source, destination, 0) != 0 ? 0 : -1;
#else
    return rename(source, destination) == 0 ? 0 : -1;
#endif
}

/**
 * 判断拉取标记是否仍在有效期内
 *
 * @param cache_path 缓存目录
 * @param ttl_seconds 有效期
 * @return 1 新鲜，0 需要拉取
 */
static int repo_cache_marker_fresh(const char* cache_path, int ttl_seconds) {
    char marker[REPO_CACHE_PATH_SIZE];
    struct stat status;
    time_t now = time(NULL);
    int written = snprintf(marker, sizeof(marker), "%s/%s", cache_path,
                           REPO_CACHE_MARKER_NAME);

    if (written < 0 || (size_t)written >= sizeof(marker)) {
        return 0;
    }
    if (stat(marker, &status) != 0) {
        return 0;
    }
    return (now - status.st_mtime) < (time_t)ttl_seconds ? 1 : 0;
}

/**
 * 刷新拉取标记
 *
 * @param cache_path 缓存目录
 */
static void repo_cache_touch_marker(const char* cache_path) {
    char marker[REPO_CACHE_PATH_SIZE];
    FILE* file;
    int written = snprintf(marker, sizeof(marker), "%s/%s", cache_path,
                           REPO_CACHE_MARKER_NAME);

    if (written < 0 || (size_t)written >= sizeof(marker)) {
        return;
    }
    file = fopen(marker, "wb");
    if (file != NULL) {
        fclose(file);
    }
}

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
                            DiffCredential* credential,
                            git_repository** out_repository) {
    git_clone_options options = GIT_CLONE_OPTIONS_INIT;

    options.bare = 1;
    options.checkout_opts.checkout_strategy = GIT_CHECKOUT_NONE;
    options.fetch_opts.callbacks.credentials = diff_credentials_cb;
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
static int repo_cache_fetch(git_repository* repo, DiffCredential* credential) {
    git_remote* remote = NULL;
    git_fetch_options options = GIT_FETCH_OPTIONS_INIT;
    int result;

    if (git_remote_lookup(&remote, repo, "origin") != 0) {
        return -1;
    }
    options.callbacks.credentials = diff_credentials_cb;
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
                                    DiffCredential* credential,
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

int repo_cache_open(const char* repo_url, const char* credential_type,
                    const char* credential_key, long long repo_id,
                    RepoCacheResult* out) {
    RepoCacheResult result;
    DiffCredential credential;
    char cache_path[REPO_CACHE_PATH_SIZE];
    char temp_path[REPO_CACHE_PATH_SIZE];
    long long started_at = repo_cache_now_ms();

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
        if (diff_temp_dir_create(temp_path, sizeof(temp_path), repo_id) != 0) {
            return -1;
        }
        if (repo_cache_clone(repo_url, temp_path, &credential,
                             &result.repository) != 0) {
            (void)diff_temp_dir_remove(temp_path);
            return -1;
        }
        memcpy(result.path, temp_path, strlen(temp_path) + 1U);
        result.cached = 0;
        result.cloned = 1;
        result.elapsed_ms = repo_cache_now_ms() - started_at;
        *out = result;
        return 0;
    }

    // 命中：直接复用缓存目录
    if (repo_cache_directory_exists(cache_path)) {
        if (repo_cache_open_existing(cache_path, &credential, &result.repository) == 0) {
            memcpy(result.path, cache_path, strlen(cache_path) + 1U);
            result.cached = 1;
            result.cloned = 0;
            result.elapsed_ms = repo_cache_now_ms() - started_at;
            fprintf(stderr,
                    "[atp-engine] repo_cache 命中 repo_id=%lld elapsed=%lldms path=%s\n",
                    repo_id, result.elapsed_ms, result.path);
            *out = result;
            return 0;
        }
        // 缓存目录损坏（被外部破坏或权限异常）时清理后按未命中处理
        REPO_CACHE_LOCK();
        (void)diff_temp_dir_remove(cache_path);
        REPO_CACHE_UNLOCK();
    }

    // 未命中：克隆到独立临时目录，再在锁内改名入缓存
    if (diff_temp_dir_create(temp_path, sizeof(temp_path), repo_id) != 0) {
        return -1;
    }
    {
        git_repository* cloned_repository = NULL;

        if (repo_cache_clone(repo_url, temp_path, &credential,
                             &cloned_repository) != 0) {
            (void)diff_temp_dir_remove(temp_path);
            return -1;
        }
        git_repository_free(cloned_repository);
    }

    REPO_CACHE_LOCK();
    if (repo_cache_directory_exists(cache_path)) {
        // 其他线程已完成克隆，丢弃本次结果
        (void)diff_temp_dir_remove(temp_path);
    } else if (repo_cache_rename(temp_path, cache_path) != 0) {
        // 其他进程抢先落位，保留对方缓存
        (void)diff_temp_dir_remove(temp_path);
    }
    REPO_CACHE_UNLOCK();

    if (git_repository_open_bare(&result.repository, cache_path) != 0) {
        // 缓存目录不可用（例如被外部破坏）时清理并失败，交由上层返回 502
        (void)diff_temp_dir_remove(cache_path);
        return -1;
    }
    repo_cache_touch_marker(cache_path);

    memcpy(result.path, cache_path, strlen(cache_path) + 1U);
    result.cached = 1;
    result.cloned = 1;
    result.elapsed_ms = repo_cache_now_ms() - started_at;
    fprintf(stderr,
            "[atp-engine] repo_cache 克隆 repo_id=%lld elapsed=%lldms path=%s\n",
            repo_id, result.elapsed_ms, result.path);
    *out = result;
    return 0;
}

void repo_cache_close(RepoCacheResult* result) {
    if (result == NULL) {
        return;
    }
    // 缓存目录归后续请求复用；只有未启用缓存时才删除独占临时目录
    if (!result->cached && result->path[0] != '\0') {
        (void)diff_temp_dir_remove(result->path);
    }
    git_repository_free(result->repository);
    result->repository = NULL;
    result->path[0] = '\0';
}

#endif /* ATP_HAVE_LIBGIT2 */
