/**
 * @file repo_cache_path.c
 * 仓库缓存路径、配置与标记辅助实现
 *
 * @Author ByDWL
 */

#include "repo_cache_path.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>

#include "common/engine_constants.h"

#if defined(_WIN32)

#include <direct.h>
#include <process.h>
#include <sys/stat.h>
#include <sys/types.h>
#include <windows.h>

#define REPO_CACHE_MKDIR(path) _mkdir(path)

#else

#include <sys/stat.h>
#include <sys/types.h>
#include <unistd.h>

#define REPO_CACHE_MKDIR(path) mkdir(path, 0700)

#endif

/** 默认拉取间隔（秒） */
#define REPO_CACHE_DEFAULT_TTL_SECONDS 300

/** FNV-1a 64 位初始值 */
#define REPO_CACHE_FNV_OFFSET 14695981039346656037ULL

/** FNV-1a 64 位质数 */
#define REPO_CACHE_FNV_PRIME 1099511628211ULL

/** 部分标准库实现未暴露 S_IFDIR，这里给出可移植兜底 */
#if !defined(S_IFDIR)
#define S_IFDIR 0040000
#endif

/**
 * 读取当前毫秒时间戳
 *
 * @return 毫秒时间戳
 */
long long repo_cache_now_ms(void) {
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
int repo_cache_enabled(void) {
    const char* flag = getenv("ATP_ENGINE_REPO_CACHE");

    if (flag == NULL || flag[0] == '\0') {
        return 1;
    }
    if (strcmp(flag, ATP_BOOL_FALSE_NUM) == 0 || strcmp(flag, ATP_BOOL_FALSE_OFF) == 0 ||
        strcmp(flag, ATP_BOOL_FALSE_STR) == 0) {
        return 0;
    }
    return 1;
}

/**
 * 读取缓存刷新间隔
 *
 * @return 秒数
 */
int repo_cache_ttl_seconds(void) {
    const char* value = getenv("ATP_ENGINE_REPO_CACHE_TTL_SECONDS");
    int ttl;

    if (value == NULL || value[0] == '\0') {
        return REPO_CACHE_DEFAULT_TTL_SECONDS;
    }
    ttl = atoi(value);
    return ttl > 0 ? ttl : REPO_CACHE_DEFAULT_TTL_SECONDS;
}

/**
 * 解析缓存根目录（未配置时回退当前工作目录）
 *
 * @param current_dir 工作目录缓冲区
 * @param size 缓冲区大小
 * @return 根目录字符串
 */
static const char* repo_cache_root_dir(char* current_dir, size_t size) {
    const char* root = getenv("ATP_ENGINE_REPO_CACHE_DIR");

    if (root != NULL && root[0] != '\0') {
        return root;
    }
#if defined(_WIN32)
    return _getcwd(current_dir, (int)size) != NULL ? current_dir : ".";
#else
    return getcwd(current_dir, size) != NULL ? current_dir : ".";
#endif
}

/**
 * 计算缓存目录路径并确保缓存根目录存在
 *
 * @param repo_url 仓库地址
 * @param credential_type 凭证类型
 * @param credential_key 凭证内容
 * @param buffer 输出缓冲区
 * @param size 缓冲区大小
 * @return 0 成功，-1 失败
 */
int repo_cache_path(const char* repo_url, const char* credential_type,
                    const char* credential_key, char* buffer, size_t size) {
    char base[REPO_CACHE_PATH_SIZE];
    char current_dir[REPO_CACHE_PATH_SIZE];
    const char* root = repo_cache_root_dir(current_dir, sizeof(current_dir));
    unsigned long long hash = REPO_CACHE_FNV_OFFSET;
    size_t root_length = strlen(root);
    int written;

    // 去掉末尾分隔符，避免拼出重复斜杠或反斜杠
    while (root_length > 0 &&
           (root[root_length - 1] == '/' || root[root_length - 1] == '\\')) {
        root_length--;
    }
    written = snprintf(base, sizeof(base), "%.*s/%s", (int)root_length, root,
                       ATP_REPO_CACHE_DIR_NAME);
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
    return (written >= 0 && (size_t)written < size) ? 0 : -1;
}

/**
 * 判断路径是否为已存在目录
 *
 * @param path 路径
 * @return 1 是，0 否
 */
int repo_cache_directory_exists(const char* path) {
    struct stat status;

    return stat(path, &status) == 0 && (status.st_mode & S_IFDIR) != 0 ? 1 : 0;
}

/**
 * 原子改名：目标已存在时失败
 *
 * @param source 源路径
 * @param destination 目标路径
 * @return 0 成功，-1 失败
 */
int repo_cache_rename(const char* source, const char* destination) {
#if defined(_WIN32)
    return MoveFileExA(source, destination, 0) != 0 ? 0 : -1;
#else
    return rename(source, destination) == 0 ? 0 : -1;
#endif
}

/**
 * 构建缓存标记文件路径
 *
 * @param cache_path 缓存目录
 * @param marker 输出缓冲区
 * @param size 缓冲区大小
 * @return 0 成功，-1 失败
 */
static int repo_cache_marker_path(const char* cache_path, char* marker, size_t size) {
    const int written = snprintf(marker, size, "%s/%s", cache_path,
                                 ATP_REPO_CACHE_MARKER_NAME);

    return (written >= 0 && (size_t)written < size) ? 0 : -1;
}

/**
 * 判断拉取标记是否仍在有效期内
 *
 * @param cache_path 缓存目录
 * @param ttl_seconds 有效期
 * @return 1 新鲜，0 需要拉取
 */
int repo_cache_marker_fresh(const char* cache_path, int ttl_seconds) {
    char marker[REPO_CACHE_PATH_SIZE];
    struct stat status;
    const time_t now = time(NULL);

    if (repo_cache_marker_path(cache_path, marker, sizeof(marker)) != 0 ||
        stat(marker, &status) != 0) {
        return 0;
    }
    return (now - status.st_mtime) < (time_t)ttl_seconds ? 1 : 0;
}

/**
 * 刷新拉取标记
 *
 * @param cache_path 缓存目录
 */
void repo_cache_touch_marker(const char* cache_path) {
    char marker[REPO_CACHE_PATH_SIZE];

    if (repo_cache_marker_path(cache_path, marker, sizeof(marker)) != 0) {
        return;
    }
#if defined(_WIN32)
    HANDLE handle = CreateFileA(marker, GENERIC_WRITE, 0, NULL, CREATE_ALWAYS,
                                FILE_ATTRIBUTE_NORMAL, NULL);

    if (handle != INVALID_HANDLE_VALUE) {
        CloseHandle(handle);
    }
#else
    FILE* file = fopen(marker, "wb");

    if (file != NULL) {
        fclose(file);
    }
#endif
}

#else
/** 未启用 libgit2 时占位，避免空翻译单元告警 */
typedef int repo_cache_path_not_built;
#endif /* ATP_HAVE_LIBGIT2 */
