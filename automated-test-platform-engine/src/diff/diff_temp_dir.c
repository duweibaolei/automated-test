/**
 * @file diff_temp_dir.c
 * Diff 模块临时目录管理实现
 * <p>
 * 从 diff_engine.c 迁出，仅包含平台相关的路径生成与递归删除。
 * </p>
 *
 * @Author ByDWL
 */

#include "diff_temp_dir.h"

#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include "common/engine_platform.h"
#include "common/engine_constants.h"

#if defined(_WIN32)

#include <process.h>
#include <windows.h>

#else

#include <dirent.h>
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
 * 生成唯一临时目录路径
 *
 * @param buffer 输出缓冲区
 * @param size 缓冲区大小
 * @param repo_id 仓库 ID
 * @return 0 成功，-1 失败
 */
int diff_temp_dir_create(char* buffer, size_t size, long long repo_id) {
    long process_id;
    long sequence;
    int written;

#if defined(_WIN32)
    char base[DIFF_TEMP_PATH_SIZE];
    const DWORD length = GetTempPathA((DWORD)sizeof(base), base);

    if (length == 0 || length >= (DWORD)sizeof(base)) {
        return -1;
    }
    process_id = (long)_getpid();
    sequence = (long)InterlockedIncrement(&g_temp_sequence);
    written = snprintf(buffer, size, "%s" ATP_TEMP_DIR_DIFF_FMT, base, process_id, repo_id, sequence);
#else
    const char* base = getenv(ATP_ENGINE_ENV_TMPDIR);
    process_id = (long)getpid();
    // 与 Windows 分支一致：原子自增的返回值即本次序号，避免二次读取造成同名目录
    sequence = (long)__sync_add_and_fetch(&g_temp_sequence, 1);
    if (base == NULL || base[0] == '\0') {
        base = ATP_ENGINE_DEFAULT_TEMP_DIR;
    }
    written = snprintf(buffer, size, "%s/" ATP_TEMP_DIR_DIFF_FMT, base, process_id, repo_id, sequence);
#endif

    // 返回值达到缓冲区容量说明已被截断，截断后的路径与实际目录不一致，必须报错
    if (written < 0 || (size_t)written >= size) {
        return -1;
    }

    return 0;
}

#if defined(_WIN32)

/**
 * 递归删除目录树（Windows）
 *
 * @param path 目录路径
 * @return 0 全部删除成功，-1 存在删除失败的项
 */
static int diff_temp_dir_remove_tree(const char* path) {
    char pattern[DIFF_TEMP_PATH_SIZE];
    char child[DIFF_TEMP_PATH_SIZE];
    WIN32_FIND_DATAA entry;
    HANDLE handle;
    int failed = 0;

    if (snprintf(pattern, sizeof(pattern), "%s\\*", path) < 0) {
        return -1;
    }

    handle = FindFirstFileA(pattern, &entry);
    if (handle != INVALID_HANDLE_VALUE) {
        do {
            if (strcmp(entry.cFileName, ".") == 0 || strcmp(entry.cFileName, "..") == 0) {
                continue;
            }
            if (snprintf(child, sizeof(child), "%s\\%s", path, entry.cFileName) < 0) {
                failed = 1;
                continue;
            }
            if ((entry.dwFileAttributes & FILE_ATTRIBUTE_DIRECTORY) != 0U) {
                if (diff_temp_dir_remove_tree(child) != 0) {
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
    } else {
        failed = 1;
    }

    if (RemoveDirectoryA(path) == 0) {
        failed = 1;
    }
    return failed ? -1 : 0;
}

#else

/**
 * 递归删除目录树（POSIX）
 *
 * @param path 目录路径
 * @return 0 全部删除成功，-1 存在删除失败的项
 */
static int diff_temp_dir_remove_tree(const char* path) {
    char child[DIFF_TEMP_PATH_SIZE];
    struct dirent* entry;
    DIR* directory;
    struct stat status;
    int failed = 0;

    directory = opendir(path);
    if (directory == NULL) {
        return -1;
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
            if (diff_temp_dir_remove_tree(child) != 0) {
                failed = 1;
            }
        } else {
            chmod(child, 0600);
            if (unlink(child) != 0) {
                failed = 1;
            }
        }
    }
    closedir(directory);

    if (rmdir(path) != 0) {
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
int diff_temp_dir_remove(const char* path) {
    int result;

    if (path == NULL || path[0] == '\0') {
        return 0;
    }
    result = diff_temp_dir_remove_tree(path);
    if (result != 0) {
        // 残留目录会随调用次数累积并耗尽临时分区，必须留下可检索的告警
        fprintf(stderr, "[atp-engine] 临时目录删除失败，需人工清理：%s\n", path);
    }
    return result;
}
