/**
 * @file test_diff_engine.c
 * Diff 引擎单元测试
 * 启用 libgit2 时在临时目录构造真实仓库并验证非空差异结果；
 * 未启用时验证明确的错误码，不接受空结果冒充成功。
 *
 * @Author ByDWL
 */

#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "bridge.h"
#include "result_free.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <git2.h>

#include "git/git_error.h"

#if defined(_WIN32)
#include <process.h>
#include <windows.h>
#else
#include <dirent.h>
#include <sys/stat.h>
#include <sys/types.h>
#include <unistd.h>
#endif

/** 路径缓冲区大小 */
#define TEST_PATH_SIZE 1024

#endif /* ATP_HAVE_LIBGIT2 */

/**
 * 简单断言宏
 */
#define ASSERT_EQ(a, b) do { \
    if ((a) != (b)) { \
        fprintf(stderr, "断言失败：%s == %s（第 %d 行）\n", #a, #b, __LINE__); \
        return 1; \
    } \
} while (0)

/**
 * 断言指针非空
 */
#define ASSERT_NOT_NULL(value) do { \
    if ((value) == NULL) { \
        fprintf(stderr, "断言失败：%s 为空（第 %d 行）\n", #value, __LINE__); \
        return 1; \
    } \
} while (0)

#if defined(ATP_HAVE_LIBGIT2)

/**
 * 递归删除目录树
 *
 * @param path 目录路径
 */
static void remove_tree(const char* path) {
#if defined(_WIN32)
    char pattern[TEST_PATH_SIZE];
    char child[TEST_PATH_SIZE];
    WIN32_FIND_DATAA entry;
    HANDLE handle;

    if (snprintf(pattern, sizeof(pattern), "%s\\*", path) < 0) {
        return;
    }
    handle = FindFirstFileA(pattern, &entry);
    if (handle != INVALID_HANDLE_VALUE) {
        do {
            if (strcmp(entry.cFileName, ".") == 0 || strcmp(entry.cFileName, "..") == 0) {
                continue;
            }
            if (snprintf(child, sizeof(child), "%s\\%s", path, entry.cFileName) < 0) {
                continue;
            }
            if ((entry.dwFileAttributes & FILE_ATTRIBUTE_DIRECTORY) != 0U) {
                remove_tree(child);
            } else {
                SetFileAttributesA(child, FILE_ATTRIBUTE_NORMAL);
                DeleteFileA(child);
            }
        } while (FindNextFileA(handle, &entry) != 0);
        FindClose(handle);
    }
    RemoveDirectoryA(path);
#else
    char child[TEST_PATH_SIZE];
    struct dirent* entry;
    DIR* directory;

    directory = opendir(path);
    if (directory != NULL) {
        while ((entry = readdir(directory)) != NULL) {
            if (strcmp(entry->d_name, ".") == 0 || strcmp(entry->d_name, "..") == 0) {
                continue;
            }
            if (snprintf(child, sizeof(child), "%s/%s", path, entry->d_name) < 0) {
                continue;
            }
            remove_tree(child);
        }
        closedir(directory);
    }
    rmdir(path);
#endif
}

/**
 * 生成唯一的测试仓库路径
 *
 * @param buffer 输出缓冲区
 * @param size 缓冲区大小
 * @return 0 成功
 */
static int make_test_repo_path(char* buffer, size_t size) {
#if defined(_WIN32)
    char base[TEST_PATH_SIZE];
    DWORD length = GetTempPathA((DWORD)sizeof(base), base);

    if (length == 0 || length >= (DWORD)sizeof(base)) {
        return -1;
    }
    if (snprintf(buffer, size, "%satp-diff-test-%ld", base, (long)_getpid()) < 0) {
        return -1;
    }
#else
    const char* base = getenv("TMPDIR");

    if (base == NULL || base[0] == '\0') {
        base = "/tmp";
    }
    if (snprintf(buffer, size, "%s/atp-diff-test-%ld", base, (long)getpid()) < 0) {
        return -1;
    }
#endif

    return 0;
}

/**
 * 写入文件内容
 *
 * @param path 文件路径
 * @param content 内容
 * @return 0 成功
 */
static int write_text_file(const char* path, const char* content) {
    FILE* file = fopen(path, "wb");

    if (file == NULL) {
        return -1;
    }
    if (fputs(content, file) < 0) {
        fclose(file);
        return -1;
    }
    fclose(file);

    return 0;
}

/**
 * 提交一个文件改动并返回提交 ID
 *
 * @param repo 仓库
 * @param repo_path 仓库工作目录
 * @param relative_path 相对路径
 * @param content 文件内容
 * @param parent 父提交（可为 NULL）
 * @param message 提交说明
 * @param out_oid 输出提交 ID
 * @return 0 成功
 */
static int commit_file_change(git_repository* repo, const char* repo_path, const char* relative_path,
                              const char* content, const git_commit* parent,
                              const char* message, git_oid* out_oid) {
    char full_path[TEST_PATH_SIZE];
    git_index* index = NULL;
    git_tree* tree = NULL;
    git_signature* signature = NULL;
    git_oid tree_oid;
    int rc;

    if (snprintf(full_path, sizeof(full_path), "%s/%s", repo_path, relative_path) < 0) {
        return -1;
    }
    if (write_text_file(full_path, content) != 0) {
        return -1;
    }

    rc = git_repository_index(&index, repo);
    if (rc != 0) {
        return -1;
    }
    rc = git_index_add_bypath(index, relative_path);
    if (rc == 0) {
        rc = git_index_write_tree(&tree_oid, index);
    }
    if (rc == 0) {
        rc = git_index_write(index);
    }
    if (rc == 0) {
        rc = git_tree_lookup(&tree, repo, &tree_oid);
    }
    if (rc == 0) {
        rc = git_signature_now(&signature, "Test", "test@example.com");
    }
    if (rc == 0) {
        if (parent != NULL) {
            rc = git_commit_create_v(out_oid, repo, "HEAD", signature, signature, NULL, message,
                                     tree, 1, parent);
        } else {
            rc = git_commit_create_v(out_oid, repo, "HEAD", signature, signature, NULL, message,
                                     tree, 0);
        }
    }

    git_signature_free(signature);
    git_tree_free(tree);
    git_index_free(index);

    return (rc == 0) ? 0 : -1;
}

/**
 * 验证真实差异结果
 *
 * @param repo_path 仓库路径
 * @param first_commit 起始提交
 * @param second_commit 结束提交
 * @return 0 通过
 */
static int verify_real_diff(const char* repo_path, const char* first_commit, const char* second_commit) {
    DiffResult result = bridge_compute_diff(1, repo_path, "main", first_commit, second_commit, NULL, NULL);

    ASSERT_EQ(result.code, 200);
    ASSERT_NOT_NULL(result.message);
    ASSERT_EQ(strstr(result.message, "skeleton") == NULL, 1);
    ASSERT_EQ(result.file_diff_count, 1);
    ASSERT_NOT_NULL(result.file_diffs);

    ASSERT_NOT_NULL(result.file_diffs[0].file_path);
    ASSERT_EQ(strcmp(result.file_diffs[0].file_path, "hello.txt"), 0);
    ASSERT_NOT_NULL(result.file_diffs[0].change_type);
    ASSERT_EQ(strcmp(result.file_diffs[0].change_type, "modified"), 0);
    ASSERT_EQ(result.file_diffs[0].additions, 2);
    ASSERT_EQ(result.file_diffs[0].deletions, 1);
    ASSERT_EQ(result.file_diffs[0].changed_line_count, 3);
    ASSERT_NOT_NULL(result.file_diffs[0].changed_lines);
    ASSERT_EQ(result.file_diffs[0].changed_lines[0], 2);
    ASSERT_EQ(result.file_diffs[0].changed_lines[1], 2);
    ASSERT_EQ(result.file_diffs[0].changed_lines[2], 4);

    /* 补丁必须带 @@ 头、上下文行与增删行，且未被截断 */
    ASSERT_NOT_NULL(result.file_diffs[0].patch);
    ASSERT_EQ(result.file_diffs[0].patch_truncated, 0);
    ASSERT_EQ(result.patch_truncated, 0);
    ASSERT_EQ(result.file_diffs[0].patch_length,
              (int)strlen(result.file_diffs[0].patch));
    ASSERT_NOT_NULL(strstr(result.file_diffs[0].patch, "@@ "));
    ASSERT_NOT_NULL(strstr(result.file_diffs[0].patch, " line1\n"));
    ASSERT_NOT_NULL(strstr(result.file_diffs[0].patch, "-line2\n"));
    ASSERT_NOT_NULL(strstr(result.file_diffs[0].patch, "+line2 modified\n"));
    ASSERT_NOT_NULL(strstr(result.file_diffs[0].patch, "+line4\n"));

    printf("test_diff_engine：补丁字节数=%d\n", result.file_diffs[0].patch_length);

    printf("test_diff_engine：%s %s 新增=%+d，删除=%d，变更行数=%d\n",
           result.file_diffs[0].file_path,
           result.file_diffs[0].change_type,
           result.file_diffs[0].additions,
           result.file_diffs[0].deletions,
           result.file_diffs[0].changed_line_count);

    diff_result_free(&result);
    ASSERT_EQ(result.file_diff_count, 0);
    ASSERT_EQ(result.file_diffs == NULL, 1);

    return 0;
}

/**
 * 验证不可达仓库返回明确错误
 *
 * @param missing_path 不存在的路径
 * @return 0 通过
 */
static int verify_unreachable_repository(const char* missing_path) {
    DiffResult result = bridge_compute_diff(2, missing_path, "main", "HEAD", "HEAD", NULL, NULL);

    ASSERT_EQ(result.code != 200, 1);
    ASSERT_NOT_NULL(result.message);
    ASSERT_EQ(strstr(result.message, "skeleton") == NULL, 1);
    ASSERT_EQ(result.file_diff_count, 0);
    ASSERT_EQ(result.file_diffs == NULL, 1);

    printf("test_diff_engine：仓库不可达 -> code=%d message=%s\n",
           result.code, result.message);

    return 0;
}

/**
 * 构造超过单文件补丁上限的内容
 *
 * @param out_size 输出字节数
 * @return 堆内存内容，失败返回 NULL
 */
static char* build_large_content(size_t* out_size) {
    const int line_count = 6000;
    const size_t capacity = 512 * 1024;
    char* buffer = (char*)malloc(capacity);
    size_t offset = 0;
    int index;

    if (buffer == NULL) {
        return NULL;
    }

    offset += (size_t)snprintf(buffer + offset, capacity - offset, "line0 added\n");
    for (index = 1; index < line_count; ++index) {
        if (index % 500 == 0) {
            buffer[offset++] = '\n';
            continue;
        }
        offset += (size_t)snprintf(buffer + offset, capacity - offset,
                                   "line%05d-0123456789012345678901234567890123456789\n", index);
    }
    buffer[offset] = '\0';
    *out_size = offset;

    return buffer;
}

/**
 * 验证超限补丁按行边界截断
 *
 * @param repo_path 仓库路径
 * @param start_commit 起始提交
 * @param end_commit 结束提交
 * @return 0 通过
 */
static int verify_truncated_patch(const char* repo_path, const char* start_commit,
                                  const char* end_commit) {
    DiffResult result = bridge_compute_diff(1, repo_path, "main", start_commit, end_commit,
                                            NULL, NULL);

    ASSERT_EQ(result.code, 200);
    ASSERT_EQ(result.file_diff_count, 1);
    ASSERT_NOT_NULL(result.file_diffs);
    ASSERT_EQ(result.file_diffs[0].patch_truncated, 1);
    ASSERT_EQ(result.patch_truncated, 1);
    ASSERT_NOT_NULL(result.file_diffs[0].patch);
    ASSERT_EQ(result.file_diffs[0].patch_length > 0, 1);
    ASSERT_EQ(result.file_diffs[0].patch_length <= 256 * 1024, 1);
    ASSERT_EQ(result.file_diffs[0].patch[result.file_diffs[0].patch_length - 1], '\n');
    /* 空行以 "+" 加换行输出, 不产生半截内容 */
    ASSERT_NOT_NULL(strstr(result.file_diffs[0].patch, "\n+\n"));

    printf("test_diff_engine：截断后补丁字节数=%d\n", result.file_diffs[0].patch_length);

    diff_result_free(&result);
    return 0;
}

/**
 * 验证仓库访问失败的映射口径
 *
 * @return 0 通过
 */
static int verify_error_mapping(void) {
    ASSERT_EQ(git_error_map_clone(GIT_EAUTH, GIT_ERROR_NONE, NULL), 401);
    ASSERT_EQ(git_error_map_clone(0, GIT_ERROR_SSH, NULL), 401);
    ASSERT_EQ(git_error_map_clone(0, GIT_ERROR_NET, NULL), 502);
    ASSERT_EQ(git_error_map_clone(0, GIT_ERROR_HTTP, NULL), 502);
    ASSERT_EQ(git_error_map_clone(0, GIT_ERROR_NONE, "403 Forbidden"), 401);
    ASSERT_EQ(git_error_map_clone(0, GIT_ERROR_NONE, "connection refused"), 502);

    printf("test_diff_engine：错误映射验证通过\n");
    return 0;
}

/**
 * 验证不存在的分支/提交返回 404 与可读提示
 *
 * @param repo_path 仓库路径
 * @param start_commit 有效的起始提交
 * @return 0 通过
 */
static int verify_missing_revisions(const char* repo_path, const char* start_commit) {
    const char* missing_oid = "0000000000000000000000000000000000000000";
    DiffResult start_missing;
    DiffResult end_missing;
    DiffResult branch_missing;

    /* 起始提交不存在 */
    start_missing = bridge_compute_diff(1, repo_path, "main", missing_oid, start_commit, NULL, NULL);
    ASSERT_EQ(start_missing.code, 404);
    ASSERT_NOT_NULL(start_missing.message);
    ASSERT_NOT_NULL(strstr(start_missing.message, "起始提交"));
    ASSERT_EQ(start_missing.file_diff_count, 0);
    ASSERT_EQ(start_missing.file_diffs == NULL, 1);

    /* 结束提交不存在 */
    end_missing = bridge_compute_diff(1, repo_path, "main", start_commit, missing_oid, NULL, NULL);
    ASSERT_EQ(end_missing.code, 404);
    ASSERT_NOT_NULL(end_missing.message);
    ASSERT_NOT_NULL(strstr(end_missing.message, "结束提交"));
    ASSERT_EQ(end_missing.file_diff_count, 0);
    ASSERT_EQ(end_missing.file_diffs == NULL, 1);

    /* 分支不存在: 未显式给结束提交时以分支名解析, 同样落 404 */
    branch_missing = bridge_compute_diff(1, repo_path, "no-such-branch", start_commit, NULL, NULL, NULL);
    ASSERT_EQ(branch_missing.code, 404);
    ASSERT_NOT_NULL(branch_missing.message);
    ASSERT_NOT_NULL(strstr(branch_missing.message, "no-such-branch"));
    ASSERT_EQ(branch_missing.file_diff_count, 0);
    ASSERT_EQ(branch_missing.file_diffs == NULL, 1);

    printf("test_diff_engine：修订不存在场景 -> start=%d end=%d branch=%d\n",
           start_missing.code, end_missing.code, branch_missing.code);

    return 0;
}

/**
 * 按需验证真实远端仓库的 diff 链路
 * 仅在设置 ATP_DIFF_TEST_REMOTE_URL 时执行; start/end 由环境变量给出, 凭证可选。
 * 凭证只从环境变量读取, 不写入代码或输出。
 *
 * @return 0 通过或未启用
 */
static int verify_remote_diff_if_requested(void) {
    const char* url = getenv("ATP_DIFF_TEST_REMOTE_URL");
    const char* start = getenv("ATP_DIFF_TEST_REMOTE_START");
    const char* end = getenv("ATP_DIFF_TEST_REMOTE_END");
    const char* credential_type = getenv("ATP_DIFF_TEST_CREDENTIAL_TYPE");
    const char* credential_key = getenv("ATP_DIFF_TEST_CREDENTIAL_KEY");
    DiffResult result;

    if (url == NULL || url[0] == '\0') {
        // 未配置远端时以 77 退出，由 ctest SKIP_RETURN_CODE 标记为跳过而不是通过
        printf("test_diff_engine：远端用例跳过（未设置 ATP_DIFF_TEST_REMOTE_URL）\n");
        return 77;
    }
    if (start == NULL || start[0] == '\0') {
        fprintf(stderr, "设置 ATP_DIFF_TEST_REMOTE_URL 时必须同时设置 ATP_DIFF_TEST_REMOTE_START\n");
        return 1;
    }

    result = bridge_compute_diff(99, url, "master", start, end, credential_type, credential_key);
    if (result.code != 200) {
        fprintf(stderr, "远端差异计算失败：code=%d message=%s\n",
                result.code, result.message == NULL ? "（空）" : result.message);
        diff_result_free(&result);
        return 1;
    }

    printf("test_diff_engine：远端差异计算成功，文件数=%d message=%s\n",
           result.file_diff_count, result.message);
    diff_result_free(&result);
    return 0;
}

/**
 * 测试入口
 *
 * @return 0 全部通过
 */
int main(void) {
    char repo_path[TEST_PATH_SIZE];
    char missing_path[TEST_PATH_SIZE];
    char first_commit[GIT_OID_HEXSZ + 1];
    char second_commit[GIT_OID_HEXSZ + 1];
    char third_commit[GIT_OID_HEXSZ + 1];
    git_repository* repo = NULL;
    git_commit* parent = NULL;
    git_commit* second_parent = NULL;
    git_oid first_oid;
    git_oid second_oid;
    git_oid third_oid;
    char* large_content = NULL;
    size_t large_size = 0;
    int rc;

    if (git_libgit2_init() < 0) {
        fprintf(stderr, "libgit2 初始化失败\n");
        return 1;
    }

    if (make_test_repo_path(repo_path, sizeof(repo_path)) != 0) {
        git_libgit2_shutdown();
        fprintf(stderr, "临时目录路径生成失败\n");
        return 1;
    }
    remove_tree(repo_path);

    rc = git_repository_init(&repo, repo_path, 0);
    if (rc != 0) {
        git_libgit2_shutdown();
        fprintf(stderr, "初始化 Git 仓库失败：%d\n", rc);
        return 1;
    }

    if (commit_file_change(repo, repo_path, "hello.txt", "line1\nline2\nline3\n", NULL,
                           "first", &first_oid) != 0) {
        fprintf(stderr, "创建首个提交失败\n");
        git_repository_free(repo);
        remove_tree(repo_path);
        git_libgit2_shutdown();
        return 1;
    }

    if (git_commit_lookup(&parent, repo, &first_oid) != 0) {
        fprintf(stderr, "查找提交失败\n");
        git_repository_free(repo);
        remove_tree(repo_path);
        git_libgit2_shutdown();
        return 1;
    }

    if (commit_file_change(repo, repo_path, "hello.txt", "line1\nline2 modified\nline3\nline4\n",
                           parent, "second", &second_oid) != 0) {
        fprintf(stderr, "创建第二个提交失败\n");
        git_commit_free(parent);
        git_repository_free(repo);
        remove_tree(repo_path);
        git_libgit2_shutdown();
        return 1;
    }

    git_commit_free(parent);
    parent = NULL;

    /* 第三个提交制造超过 256KB 的补丁, 验证按行边界截断 */
    large_content = build_large_content(&large_size);
    if (large_content == NULL || large_size == 0 ||
        git_commit_lookup(&second_parent, repo, &second_oid) != 0 ||
        commit_file_change(repo, repo_path, "hello.txt", large_content, second_parent,
                           "third", &third_oid) != 0) {
        fprintf(stderr, "创建第三个提交失败\n");
        free(large_content);
        git_commit_free(second_parent);
        git_repository_free(repo);
        remove_tree(repo_path);
        git_libgit2_shutdown();
        return 1;
    }
    free(large_content);
    git_commit_free(second_parent);
    git_repository_free(repo);

    git_oid_tostr(first_commit, sizeof(first_commit), &first_oid);
    git_oid_tostr(second_commit, sizeof(second_commit), &second_oid);
    git_oid_tostr(third_commit, sizeof(third_commit), &third_oid);

    if (verify_real_diff(repo_path, first_commit, second_commit) != 0) {
        remove_tree(repo_path);
        git_libgit2_shutdown();
        return 1;
    }

    if (verify_missing_revisions(repo_path, first_commit) != 0) {
        remove_tree(repo_path);
        git_libgit2_shutdown();
        return 1;
    }

    if (verify_truncated_patch(repo_path, second_commit, third_commit) != 0) {
        remove_tree(repo_path);
        git_libgit2_shutdown();
        return 1;
    }

    if (snprintf(missing_path, sizeof(missing_path), "%s/does-not-exist", repo_path) < 0) {
        remove_tree(repo_path);
        git_libgit2_shutdown();
        return 1;
    }

    if (verify_unreachable_repository(missing_path) != 0) {
        remove_tree(repo_path);
        git_libgit2_shutdown();
        return 1;
    }

    if (verify_error_mapping() != 0) {
        remove_tree(repo_path);
        git_libgit2_shutdown();
        return 1;
    }

    {
        const int remote_status = verify_remote_diff_if_requested();

        if (remote_status == 77) {
            // 远端用例被跳过：本地断言已全部执行，整体标记为跳过
            remove_tree(repo_path);
            git_libgit2_shutdown();
            return 77;
        }
        if (remote_status != 0) {
            remove_tree(repo_path);
            git_libgit2_shutdown();
            return 1;
        }
    }

    remove_tree(repo_path);
    git_libgit2_shutdown();

    printf("test_diff_engine：全部通过\n");
    return 0;
}

#else /* ATP_HAVE_LIBGIT2 */

/**
 * 测试入口（未编译 libgit2 支持）
 *
 * @return 0 全部通过
 */
int main(void) {
    DiffResult result = bridge_compute_diff(
        1,
        "https://github.com/test",
        "main",
        "abc123",
        "def456",
        "ssh",
        "ssh-rsa AAA..."
    );

    ASSERT_EQ(result.code, 501);
    ASSERT_EQ(result.file_diff_count, 0);
    ASSERT_EQ(result.file_diffs, NULL);
    ASSERT_NOT_NULL(result.message);
    ASSERT_EQ(strstr(result.message, "libgit2") == NULL, 0);

    printf("test_diff_engine：全部通过（未启用 libgit2）\n");
    return 0;
}

#endif /* ATP_HAVE_LIBGIT2 */
