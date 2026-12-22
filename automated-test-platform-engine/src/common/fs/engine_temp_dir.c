/**
 * @file engine_temp_dir.c
 * 引擎公共临时目录工具实现
 * <p>
 * 仅包含平台相关的路径生成与递归删除，不感知业务模块。
 * </p>
 *
 * @Author ByDWL
 */

#include "common/fs/engine_temp_dir.h"

#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "common/engine_constants.h"
#include "common/engine_platform.h"

#if defined(_WIN32)

#include <process.h>
#include <windows.h>

#else

#include <dirent.h>
#include <errno.h>
#include <sys/stat.h>
#include <sys/types.h>
#include <unistd.h>

#endif

/** 临时目录序号 */
#if defined(_WIN32)
static volatile LONG g_temp_sequence = 0;
#else
static volatile long g_temp_sequence = 0;
#endif

/**
 * 读取下一个临时目录序号
 *
 * @return 递增后的序号
 */
static long engine_temp_seq_next(void) {
#if defined(_WIN32)
    return (long)InterlockedIncrement(&g_temp_sequence);
#else
    // 与 Windows 分支一致：原子自增的返回值即本次序号，避免二次读取造成同名目录
    return (long)__sync_add_and_fetch(&g_temp_sequence, 1);
#endif
}

/**
 * 读取当前进程号
 *
 * @return 进程号
 */
static long engine_temp_process_id(void) {
#if defined(_WIN32)
    return (long)_getpid();
#else
    return (long)getpid();
#endif
}

/**
 * 解析临时目录根路径
 *
 * @param root 显式根目录，可为空
 * @param base 输出缓冲区
 * @param size 缓冲区大小
 * @return 0 成功，-1 失败
 */
static int engine_temp_resolve_base(const char* root, char* base, size_t size) {
    int written;

    if (root != NULL && root[0] != '\0') {
        written = snprintf(base, size, "%s", root);
    } else {
#if defined(_WIN32)
        const DWORD length = GetTempPathA((DWORD)size, base);

        return (length > 0 && length < (DWORD)size) ? 0 : -1;
#else
        const char* environment = getenv(ATP_ENGINE_ENV_TMPDIR);
        const char* fallback = (environment != NULL && environment[0] != '\0')
                                   ? environment
                                   : ATP_ENGINE_DEFAULT_TEMP_DIR;

        written = snprintf(base, size, "%s", fallback);
#endif
    }
    return (written >= 0 && (size_t)written < size) ? 0 : -1;
}

/**
 * 去掉路径末尾分隔符
 *
 * @param base 路径
 * @return 去掉后的长度
 */
static size_t engine_temp_trim_trailing_separator(char* base) {
    size_t length = strlen(base);

    while (length > 0 && (base[length - 1] == '/' || base[length - 1] == '\\')) {
        --length;
    }
    base[length] = '\0';
    return length;
}

/**
 * 生成唯一临时目录路径
 *
 * @param root 根目录
 * @param buffer 输出缓冲区
 * @param size 缓冲区大小
 * @param repo_id 仓库 ID
 * @return 0 成功，-1 失败
 */
int engine_temp_dir_create_in(const char* root, char* buffer, size_t size, long long repo_id) {
    char base[ENGINE_TEMP_PATH_SIZE];
    size_t base_length;
    long process_id;
    long sequence;
    int written;

    if (buffer == NULL || size == 0U || engine_temp_resolve_base(root, base, sizeof(base)) != 0) {
        return -1;
    }
    base_length = engine_temp_trim_trailing_separator(base);
    if (base_length == 0U) {
        return -1;
    }
    process_id = engine_temp_process_id();
    sequence = engine_temp_seq_next();
#if defined(_WIN32)
    written = snprintf(buffer, size, "%.*s\\" ATP_TEMP_DIR_DIFF_FMT, (int)base_length, base,
                       process_id, repo_id, sequence);
#else
    written = snprintf(buffer, size, "%.*s/" ATP_TEMP_DIR_DIFF_FMT, (int)base_length, base,
                       process_id, repo_id, sequence);
#endif
    // 返回值达到缓冲区容量说明已被截断，截断后的路径与实际目录不一致，必须报错
    return (written >= 0 && (size_t)written < size) ? 0 : -1;
}

/**
 * 生成唯一临时目录路径（系统临时目录）
 *
 * @param buffer 输出缓冲区
 * @param size 缓冲区大小
 * @param repo_id 仓库 ID
 * @return 0 成功，-1 失败
 */
int engine_temp_dir_create(char* buffer, size_t size, long long repo_id) {
    return engine_temp_dir_create_in(NULL, buffer, size, repo_id);
}

#if defined(_WIN32)

/**
 * 递归删除目录树（Windows）
 *
 * @param path 目录路径
 * @return 0 成功或目录不存在，-1 存在删除失败的项
 */
static int engine_temp_remove_tree(const char* path) {
    char pattern[ENGINE_TEMP_PATH_SIZE];
    char child[ENGINE_TEMP_PATH_SIZE];
    WIN32_FIND_DATAA entry;
    HANDLE handle;
    int failed = 0;

    if (snprintf(pattern, sizeof(pattern), "%s\\*", path) < 0) {
        return -1;
    }
    handle = FindFirstFileA(pattern, &entry);
    if (handle == INVALID_HANDLE_VALUE) {
        const DWORD error = GetLastError();

        return (error == ERROR_FILE_NOT_FOUND || error == ERROR_PATH_NOT_FOUND) ? 0 : -1;
    }
    do {
        if (strcmp(entry.cFileName, ".") == 0 || strcmp(entry.cFileName, "..") == 0) {
            continue;
        }
        if (snprintf(child, sizeof(child), "%s\\%s", path, entry.cFileName) < 0) {
            failed = 1;
            continue;
        }
        if ((entry.dwFileAttributes & FILE_ATTRIBUTE_DIRECTORY) != 0U) {
            if (engine_temp_remove_tree(child) != 0) {
                failed = 1;
            }
        } else {
            // git 对象文件可能带只读属性，需先清除
            SetFileAttributesA(child, FILE_ATTRIBUTE_NORMAL);
            if (DeleteFileA(child) == 0) {
                failed = 1;
            }
        }
    } while (FindNextFileA(handle, &entry) != 0);
    FindClose(handle);

    if (RemoveDirectoryA(path) == 0 && GetLastError() != ERROR_PATH_NOT_FOUND) {
        failed = 1;
    }
    return failed ? -1 : 0;
}

#else

/**
 * 递归删除目录树（POSIX）
 *
 * @param path 目录路径
 * @return 0 成功或目录不存在，-1 存在删除失败的项
 */
static int engine_temp_remove_tree(const char* path) {
    char child[ENGINE_TEMP_PATH_SIZE];
    struct dirent* entry;
    DIR* directory;
    struct stat status;
    int failed = 0;

    directory = opendir(path);
    if (directory == NULL) {
        return errno == ENOENT ? 0 : -1;
    }
    while ((entry = readdir(directory)) != NULL) {
        if (strcmp(entry->d_name, ".") == 0 || strcmp(entry->d_name, "..") == 0) {
            continue;
        }
        if (snprintf(child, sizeof(child), "%s/%s", path, entry->d_name) < 0) {
            failed = 1;
            continue;
        }
        if (stat(child, &status) == 0 && S_ISDIR(status.st_mode)) {
            if (engine_temp_remove_tree(child) != 0) {
                failed = 1;
            }
        } else {
            chmod(child, 0600);
            if (unlink(child) != 0 && errno != ENOENT) {
                failed = 1;
            }
        }
    }
    closedir(directory);

    if (rmdir(path) != 0 && errno != ENOENT) {
        failed = 1;
    }
    return failed ? -1 : 0;
}

#endif /* _WIN32 */

/**
 * 递归删除目录树
 *
 * @param path 目录路径
 * @return 0 成功（或无需删除），-1 存在无法删除的项
 */
int engine_temp_dir_remove(const char* path) {
    int result;

    if (path == NULL || path[0] == '\0') {
        return 0;
    }
    result = engine_temp_remove_tree(path);
    if (result != 0) {
        // 残留目录会随调用次数累积并耗尽临时分区，必须留下可检索的告警
        fprintf(stderr, "[atp-engine] 临时目录删除失败，需人工清理：%s\n", path);
    }
    return result;
}
