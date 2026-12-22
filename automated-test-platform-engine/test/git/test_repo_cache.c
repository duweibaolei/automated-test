/**
 * @file test_repo_cache.c
 * 仓库克隆缓存测试
 * <p>
 * 在本地临时仓库上验证：首次打开发生克隆、第二次打开复用缓存不再克隆、
 * 命中路径一致，以及关闭缓存开关时退化为独占临时目录并在关闭后删除。
 * </p>
 *
 * @Author ByDWL
 */

#include "git/cache/repo_cache.h"

#include "common/fs/engine_temp_dir.h"

#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>

#include <git2.h>

#if defined(_WIN32)
#include <direct.h>
#include <process.h>
#include <windows.h>
#else
#include <sys/stat.h>
#include <sys/types.h>
#include <unistd.h>
#endif

#define ASSERT_EQ(a, b) do { \
    if ((a) != (b)) { \
        fprintf(stderr, "断言失败：%s == %s（第 %d 行）\n", #a, #b, __LINE__); \
        return 1; \
    } \
} while (0)

/**
 * 写入环境变量
 *
 * @param name 变量名
 * @param value 变量值
 */
static void set_env(const char* name, const char* value) {
#if defined(_WIN32)
    _putenv_s(name, value);
#else
    setenv(name, value, 1);
#endif
}

/**
 * 清除环境变量
 *
 * @param name 变量名
 */
static void unset_env(const char* name) {
#if defined(_WIN32)
    _putenv_s(name, "");
#else
    unsetenv(name);
#endif
}

/**
 * 写入用于首次提交的源文件
 *
 * @param path 文件路径
 * @return 0 成功，-1 失败
 */
static int write_source_file(const char* path) {
#if defined(_WIN32)
    HANDLE handle = CreateFileA(path, GENERIC_WRITE, 0, NULL, CREATE_ALWAYS,
                                FILE_ATTRIBUTE_NORMAL, NULL);
    const char content[] = "hello\n";
    DWORD written = 0;

    if (handle == INVALID_HANDLE_VALUE) {
        return -1;
    }
    if (!WriteFile(handle, content, (DWORD)(sizeof(content) - 1U), &written, NULL) ||
        written != (DWORD)(sizeof(content) - 1U)) {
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
    if (fputs("hello\n", file) < 0) {
        fclose(file);
        return -1;
    }
    return fclose(file) == 0 ? 0 : -1;
#endif
}

/**
 * 创建带一次提交的本地仓库
 *
 * @param path 仓库目录
 * @return 0 成功，-1 失败
 */
static int create_source_repository(const char* path) {
    git_repository* repository = NULL;
    git_index* index = NULL;
    git_signature* signature = NULL;
    git_tree* tree = NULL;
    git_oid tree_id;
    git_oid commit_id;
    char file_path[1024];
    int result = -1;

#if defined(_WIN32)
    if (_mkdir(path) != 0) {
        return -1;
    }
#else
    if (mkdir(path, 0700) != 0) {
        return -1;
    }
#endif
    if (git_repository_init(&repository, path, 0) != 0) {
        return -1;
    }
    if (snprintf(file_path, sizeof(file_path), "%s/a.txt", path) < 0 ||
        write_source_file(file_path) != 0) {
        goto cleanup;
    }

    if (git_repository_index(&index, repository) != 0 ||
        git_index_add_bypath(index, "a.txt") != 0 ||
        git_index_write(index) != 0 ||
        git_index_write_tree(&tree_id, index) != 0 ||
        git_tree_lookup(&tree, repository, &tree_id) != 0 ||
        git_signature_new(&signature, "tester", "tester@example.com",
                          (git_time_t)time(NULL), 0) != 0 ||
        git_commit_create(&commit_id, repository, "HEAD", signature, signature,
                          NULL, "init", tree, 0, NULL) != 0) {
        goto cleanup;
    }
    result = 0;

cleanup:
    git_signature_free(signature);
    git_tree_free(tree);
    git_index_free(index);
    git_repository_free(repository);
    return result;
}

/**
 * 判断路径是否不存在
 *
 * @param path 路径
 * @return 1 不存在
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
 * 测试入口
 *
 * @return 0 全部通过
 */
int main(void) {
    char source[512];
    char cache_root[512];
    char first_path[REPO_CACHE_PATH_SIZE];
    RepoCacheResult first;
    RepoCacheResult second;
    RepoCacheResult uncached;
#if defined(_WIN32)
    const long process_id = (long)_getpid();
    char temp_root[512];
    const DWORD temp_length = GetTempPathA((DWORD)sizeof(temp_root), temp_root);
#else
    const long process_id = (long)getpid();
#endif

#if defined(_WIN32)
    if (temp_length == 0 || temp_length >= (DWORD)sizeof(temp_root) ||
        snprintf(source, sizeof(source), "%satp-cache-src-%ld", temp_root, process_id) < 0 ||
        snprintf(cache_root, sizeof(cache_root), "%satp-cache-root-%ld", temp_root, process_id) < 0) {
        return 1;
    }
#else
    if (snprintf(source, sizeof(source), "/tmp/atp-cache-src-%ld", process_id) < 0 ||
        snprintf(cache_root, sizeof(cache_root), "/tmp/atp-cache-root-%ld", process_id) < 0) {
        return 1;
    }
#endif
    // 用例直接调用仓库缓存，需自行初始化 libgit2 全局状态
    if (git_libgit2_init() < 0) {
        fprintf(stderr, "断言失败：libgit2 初始化失败\n");
        return 1;
    }
    // 清理上次异常退出可能留下的目录
    (void)engine_temp_dir_remove(source);
    (void)engine_temp_dir_remove(cache_root);
    // 缓存根目录由用例提供，需先建立，仓库缓存只在其下创建一层
#if defined(_WIN32)
    if (_mkdir(cache_root) != 0) {
        fprintf(stderr, "断言失败：缓存根目录创建失败\n");
        return 1;
    }
#else
    if (mkdir(cache_root, 0700) != 0) {
        fprintf(stderr, "断言失败：缓存根目录创建失败\n");
        return 1;
    }
#endif

    if (create_source_repository(source) != 0) {
        fprintf(stderr, "断言失败：本地源仓库创建失败\n");
        return 1;
    }
    set_env("ATP_ENGINE_REPO_CACHE_DIR", cache_root);
    unset_env("ATP_ENGINE_REPO_CACHE");

    ASSERT_EQ(repo_cache_open(source, "none", "", 1LL, &first), 0);
    ASSERT_EQ(first.cached, 1);
    ASSERT_EQ(first.cloned, 1);
    memcpy(first_path, first.path, sizeof(first_path));
    repo_cache_close(&first);

    ASSERT_EQ(repo_cache_open(source, "none", "", 1LL, &second), 0);
    ASSERT_EQ(second.cached, 1);
    // 同一仓库第二次请求不再克隆
    ASSERT_EQ(second.cloned, 0);
    ASSERT_EQ(strcmp(first_path, second.path) == 0, 1);
    ASSERT_EQ(path_absent(first_path), 0);
    repo_cache_close(&second);

    // 未配置缓存目录时默认落在当前工作目录下的 atp-engine-repo-cache
    unset_env("ATP_ENGINE_REPO_CACHE_DIR");
    unset_env("TMPDIR");
    {
        RepoCacheResult defaulted;
        char defaulted_path[REPO_CACHE_PATH_SIZE];
        char current_dir[512];
        char* slash;

#if defined(_WIN32)
        ASSERT_EQ(_getcwd(current_dir, (int)sizeof(current_dir)) != NULL, 1);
#else
        ASSERT_EQ(getcwd(current_dir, sizeof(current_dir)) != NULL, 1);
#endif
        ASSERT_EQ(repo_cache_open(source, "none", "", 1LL, &defaulted), 0);
        ASSERT_EQ(strncmp(defaulted.path, current_dir, strlen(current_dir)) == 0, 1);
        ASSERT_EQ(strstr(defaulted.path, "atp-engine-repo-cache/") != NULL, 1);
        memcpy(defaulted_path, defaulted.path, sizeof(defaulted_path));
        repo_cache_close(&defaulted);
        (void)engine_temp_dir_remove(defaulted_path);
        slash = strrchr(defaulted_path, '/');
        if (slash != NULL) {
            *slash = '\0';
            (void)engine_temp_dir_remove(defaulted_path);
        }
    }

    set_env("ATP_ENGINE_REPO_CACHE", "0");
    ASSERT_EQ(repo_cache_open(source, "none", "", 1LL, &uncached), 0);
    ASSERT_EQ(uncached.cached, 0);
    ASSERT_EQ(uncached.cloned, 1);
    {
        char uncached_path[REPO_CACHE_PATH_SIZE];

        memcpy(uncached_path, uncached.path, sizeof(uncached_path));
        repo_cache_close(&uncached);
        // 关闭缓存时使用独占临时目录，关闭后必须被清理
        ASSERT_EQ(path_absent(uncached_path), 1);
    }

    unset_env("ATP_ENGINE_REPO_CACHE");
    unset_env("ATP_ENGINE_REPO_CACHE_DIR");
    (void)engine_temp_dir_remove(source);
    (void)engine_temp_dir_remove(cache_root);
    git_libgit2_shutdown();

    printf("test_repo_cache：全部通过\n");
    return 0;
}
