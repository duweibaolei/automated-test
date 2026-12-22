/**
 * @file test_engine_temp_dir.c
 * 引擎公共临时目录并发用例
 * <p>
 * 验证同一 repo_id 的多线程路径生成互不相同，以及生成的目录可被完整删除。
 * </p>
 *
 * @Author ByDWL
 */

#include "common/fs/engine_temp_dir.h"

#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#if defined(_WIN32)
#include <direct.h>
#include <process.h>
#include <windows.h>
#else
#include <pthread.h>
#include <sys/stat.h>
#include <sys/types.h>
#include <unistd.h>
#endif

/** 线程数 */
#define THREAD_COUNT 8

/** 每个线程生成的路径数 */
#define PATHS_PER_THREAD 16

/** 路径缓冲区大小 */
#define PATH_BUFFER_SIZE 1024

/** 全部生成路径 */
static char g_paths[THREAD_COUNT * PATHS_PER_THREAD][PATH_BUFFER_SIZE];

/**
 * 并发生成路径的工作函数
 *
 * @param argument 线程参数（线程序号）
 * @return 0 成功，-1 失败
 */
#if defined(_WIN32)
static DWORD WINAPI generate_paths(LPVOID argument) {
    const int thread_index = (int)(intptr_t)argument;
#else
static void* generate_paths(void* argument) {
    const int thread_index = (int)(intptr_t)argument;
#endif
    int offset;

    for (offset = 0; offset < PATHS_PER_THREAD; offset++) {
        const int index = thread_index * PATHS_PER_THREAD + offset;

        // 同一线程内固定 repo_id，复现同仓库并发请求场景
        if (engine_temp_dir_create(g_paths[index], PATH_BUFFER_SIZE, 42LL) != 0) {
#if defined(_WIN32)
            return 1;
#else
            return (void*)(intptr_t)1;
#endif
        }
    }
#if defined(_WIN32)
    return 0;
#else
    return NULL;
#endif
}

/**
 * 逐对比较生成路径是否唯一
 *
 * @return 0 全部唯一，1 存在重复
 */
static int assert_paths_unique(void) {
    const int total = THREAD_COUNT * PATHS_PER_THREAD;
    int left;
    int right;

    for (left = 0; left < total; left++) {
        if (g_paths[left][0] == '\0') {
            fprintf(stderr, "断言失败：第 %d 个路径为空\n", left);
            return 1;
        }
        for (right = left + 1; right < total; right++) {
            if (strcmp(g_paths[left], g_paths[right]) == 0) {
                fprintf(stderr, "断言失败：路径重复 %s\n", g_paths[left]);
                return 1;
            }
        }
    }
    return 0;
}

/**
 * 判断目录是否已不存在
 *
 * @param path 目录路径
 * @return 1 已不存在，0 仍然存在
 */
static int path_absent(const char* path) {
#if defined(_WIN32)
    return GetFileAttributesA(path) == INVALID_FILE_ATTRIBUTES ? 1 : 0;
#else
    struct stat status;

    return stat(path, &status) != 0 ? 1 : 0;
#endif
}

/**
 * 在临时目录内写入探针文件
 *
 * @param path 文件路径
 * @param content 文件内容
 * @return 0 成功，-1 失败
 */
static int write_probe_file(const char* path, const char* content) {
#if defined(_WIN32)
    HANDLE handle = CreateFileA(path, GENERIC_WRITE, 0, NULL, CREATE_ALWAYS,
                                FILE_ATTRIBUTE_NORMAL, NULL);
    const DWORD expected = (DWORD)strlen(content);
    DWORD written = 0;

    if (handle == INVALID_HANDLE_VALUE) {
        return -1;
    }
    if (!WriteFile(handle, content, expected, &written, NULL) || written != expected) {
        CloseHandle(handle);
        return -1;
    }
    CloseHandle(handle);
    return 0;
#else
    FILE* file = fopen(path, "wb");

    if (file == NULL) {
        return -1;
    }
    if (fputs(content, file) < 0) {
        fclose(file);
        return -1;
    }
    return fclose(file) == 0 ? 0 : -1;
#endif
}

/**
 * 验证路径可创建并被完整删除
 *
 * @return 0 成功，1 失败
 */
static int assert_create_and_remove(void) {
    char path[PATH_BUFFER_SIZE];
    char child[PATH_BUFFER_SIZE];

    if (engine_temp_dir_create(path, sizeof(path), 7LL) != 0) {
        fprintf(stderr, "断言失败：路径生成失败\n");
        return 1;
    }
#if defined(_WIN32)
    if (_mkdir(path) != 0) {
#else
    if (mkdir(path, 0700) != 0) {
#endif
        fprintf(stderr, "断言失败：目录创建失败 %s\n", path);
        return 1;
    }
    if (snprintf(child, sizeof(child), "%s/HEAD", path) < 0 ||
        write_probe_file(child, "ref: refs/heads/main\n") != 0) {
        fprintf(stderr, "断言失败：文件创建失败 %s\n", child);
        return 1;
    }

    if (engine_temp_dir_remove(path) != 0) {
        fprintf(stderr, "断言失败：目录删除返回失败 %s\n", path);
        return 1;
    }

    if (!path_absent(path)) {
        fprintf(stderr, "断言失败：目录未被删除 %s\n", path);
        return 1;
    }

    return 0;
}

/**
 * 验证删除不存在的目录按幂等成功处理
 *
 * @return 0 成功，1 失败
 */
static int assert_remove_missing_is_idempotent(void) {
    char path[PATH_BUFFER_SIZE];

    if (engine_temp_dir_create(path, sizeof(path), 11LL) != 0) {
        return 1;
    }
    if (!path_absent(path)) {
        return 1;
    }
    if (engine_temp_dir_remove(path) != 0) {
        fprintf(stderr, "断言失败：删除不存在的目录未返回成功 %s\\n", path);
        return 1;
    }
    return 0;
}

/**
 * 验证基路径过长时明确失败而不是静默截断
 *
 * @return 0 成功，1 失败
 */
static int assert_reject_truncated_path(void) {
#if defined(_WIN32)
    // Windows 基路径来自 GetTempPathA，无法通过环境变量构造超长场景
    return 0;
#else
    char oversized[PATH_BUFFER_SIZE * 2];
    char path[PATH_BUFFER_SIZE];
    char saved[PATH_BUFFER_SIZE];
    const char* original = getenv("TMPDIR");
    int has_saved = 0;
    size_t index;
    int rejected;

    if (original != NULL && strlen(original) < sizeof(saved)) {
        memcpy(saved, original, strlen(original) + 1);
        has_saved = 1;
    }
    for (index = 0; index < sizeof(oversized) - 1; index++) {
        oversized[index] = 'a';
    }
    oversized[sizeof(oversized) - 1] = '\0';
    if (setenv("TMPDIR", oversized, 1) != 0) {
        return 1;
    }

    rejected = engine_temp_dir_create(path, sizeof(path), 9LL) != 0;

    if (has_saved) {
        setenv("TMPDIR", saved, 1);
    } else {
        unsetenv("TMPDIR");
    }

    if (!rejected) {
        fprintf(stderr, "断言失败：超长基路径未被拒绝\n");
        return 1;
    }
    return 0;
#endif
}

/**
 * 测试入口
 *
 * @return 0 全部通过
 */
int main(void) {
#if defined(_WIN32)
    HANDLE threads[THREAD_COUNT];
    int index;
#else
    pthread_t threads[THREAD_COUNT];
    int index;
#endif

    for (index = 0; index < THREAD_COUNT; index++) {
#if defined(_WIN32)
        threads[index] = CreateThread(NULL, 0, generate_paths, (LPVOID)(intptr_t)index, 0, NULL);
        if (threads[index] == NULL) {
            fprintf(stderr, "线程创建失败：%d\n", index);
            return 1;
        }
#else
        if (pthread_create(&threads[index], NULL, generate_paths, (void*)(intptr_t)index) != 0) {
            fprintf(stderr, "线程创建失败：%d\n", index);
            return 1;
        }
#endif
    }
    for (index = 0; index < THREAD_COUNT; index++) {
#if defined(_WIN32)
        WaitForSingleObject(threads[index], INFINITE);
        CloseHandle(threads[index]);
#else
        pthread_join(threads[index], NULL);
#endif
    }

    if (assert_paths_unique() != 0) {
        return 1;
    }
    if (assert_create_and_remove() != 0) {
        return 1;
    }
    if (assert_remove_missing_is_idempotent() != 0) {
        return 1;
    }
    if (assert_reject_truncated_path() != 0) {
        return 1;
    }

    printf("test_engine_temp_dir：全部通过（%d 个路径唯一）\n", THREAD_COUNT * PATHS_PER_THREAD);
    return 0;
}

