/**
 * @file test_impact_analyzer.c
 * 影响分析端到端定向测试
 * 用黄金样本仓库验证「改了这个文件，确实影响了那些文件」，断言具体的下游文件、
 * 符号条目与传递深度，而不是仅断言返回非空。
 *
 * @Author ByDWL
 */

#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#if defined(_WIN32)
#include <windows.h>
#include <process.h>
#else
#include <dirent.h>
#include <errno.h>
#include <sys/stat.h>
#include <unistd.h>
#endif

#include <git2.h>

#include "bridge.h"
#include "result_free.h"

/** 断言宏 */
#define ASSERT_TRUE(condition, message)                                       \
    do {                                                                      \
        if (!(condition)) {                                                   \
            fprintf(stderr, "失败 %s:%d：%s\n", __FILE__, __LINE__, message); \
            return 1;                                                         \
        }                                                                     \
    } while (0)

/**
 * 创建目录
 *
 * @param path 路径
 * @return 0 成功
 */
static int make_directory(const char* path) {
#if defined(_WIN32)
    if (CreateDirectoryA(path, NULL) == 0) {
        DWORD error = GetLastError();

        if (error != ERROR_ALREADY_EXISTS) {
            return -1;
        }
    }
#else
    if (mkdir(path, 0777) != 0 && errno != EEXIST) {
        return -1;
    }
#endif
    return 0;
}

/**
 * 递归删除目录
 *
 * @param path 路径
 * @return 0 成功
 */
static int remove_tree(const char* path) {
#if defined(_WIN32)
    char pattern[1024];
    WIN32_FIND_DATAA data;
    HANDLE handle;

    (void)snprintf(pattern, sizeof(pattern), "%s\\*", path);
    handle = FindFirstFileA(pattern, &data);
    if (handle != INVALID_HANDLE_VALUE) {
        do {
            char child[1024];

            if (strcmp(data.cFileName, ".") == 0 || strcmp(data.cFileName, "..") == 0) {
                continue;
            }
            (void)snprintf(child, sizeof(child), "%s\\%s", path, data.cFileName);
            if ((data.dwFileAttributes & FILE_ATTRIBUTE_DIRECTORY) != 0) {
                (void)remove_tree(child);
            } else {
                (void)DeleteFileA(child);
            }
        } while (FindNextFileA(handle, &data) != 0);
        FindClose(handle);
    }
    (void)RemoveDirectoryA(path);
#else
    DIR* directory = opendir(path);
    struct dirent* entry;

    if (directory != NULL) {
        while ((entry = readdir(directory)) != NULL) {
            char child[1024];

            if (strcmp(entry->d_name, ".") == 0 || strcmp(entry->d_name, "..") == 0) {
                continue;
            }
            (void)snprintf(child, sizeof(child), "%s/%s", path, entry->d_name);
            if (entry->d_type == DT_DIR) {
                (void)remove_tree(child);
            } else {
                (void)remove(child);
            }
        }
        closedir(directory);
    }
    (void)rmdir(path);
#endif
    return 0;
}

/**
 * 递归复制目录
 *
 * @param source 源目录
 * @param target 目标目录
 * @return 0 成功
 */
static int copy_tree(const char* source, const char* target) {
    if (make_directory(target) != 0) {
        return -1;
    }

#if defined(_WIN32)
    {
        char pattern[1024];
        WIN32_FIND_DATAA data;
        HANDLE handle;

        (void)snprintf(pattern, sizeof(pattern), "%s\\*", source);
        handle = FindFirstFileA(pattern, &data);
        if (handle == INVALID_HANDLE_VALUE) {
            return -1;
        }
        do {
            char source_child[1024];
            char target_child[1024];

            if (strcmp(data.cFileName, ".") == 0 || strcmp(data.cFileName, "..") == 0) {
                continue;
            }
            (void)snprintf(source_child, sizeof(source_child), "%s\\%s", source, data.cFileName);
            (void)snprintf(target_child, sizeof(target_child), "%s\\%s", target, data.cFileName);
            if ((data.dwFileAttributes & FILE_ATTRIBUTE_DIRECTORY) != 0) {
                if (copy_tree(source_child, target_child) != 0) {
                    FindClose(handle);
                    return -1;
                }
            } else if (CopyFileA(source_child, target_child, FALSE) == 0) {
                FindClose(handle);
                return -1;
            }
        } while (FindNextFileA(handle, &data) != 0);
        FindClose(handle);
    }
#else
    {
        DIR* directory = opendir(source);
        struct dirent* entry;

        if (directory == NULL) {
            return -1;
        }
        while ((entry = readdir(directory)) != NULL) {
            char source_child[1024];
            char target_child[1024];

            if (strcmp(entry->d_name, ".") == 0 || strcmp(entry->d_name, "..") == 0) {
                continue;
            }
            (void)snprintf(source_child, sizeof(source_child), "%s/%s", source, entry->d_name);
            (void)snprintf(target_child, sizeof(target_child), "%s/%s", target, entry->d_name);
            if (entry->d_type == DT_DIR) {
                if (copy_tree(source_child, target_child) != 0) {
                    closedir(directory);
                    return -1;
                }
            } else {
                FILE* input = fopen(source_child, "rb");
                FILE* output = fopen(target_child, "wb");
                char buffer[4096];
                size_t read_size;

                if (input == NULL || output == NULL) {
                    if (input != NULL) {
                        fclose(input);
                    }
                    if (output != NULL) {
                        fclose(output);
                    }
                    closedir(directory);
                    return -1;
                }
                while ((read_size = fread(buffer, 1U, sizeof(buffer), input)) > 0U) {
                    (void)fwrite(buffer, 1U, read_size, output);
                }
                fclose(input);
                fclose(output);
            }
        }
        closedir(directory);
    }
#endif
    return 0;
}

/**
 * 在临时目录创建带 main 分支的样本仓库
 *
 * @param repo_path 输出仓库路径
 * @param capacity 容量
 * @return 0 成功
 */
static int create_sample_repository(char* repo_path, size_t capacity) {
#if defined(_WIN32)
    int process_id = _getpid();
    char temp_root[MAX_PATH];
    DWORD length = GetTempPathA(MAX_PATH, temp_root);
#else
    int process_id = (int)getpid();
    const char* temp_root = "/tmp/";
    size_t length = strlen(temp_root);
#endif
    git_repository* repository = NULL;
    git_index* index = NULL;
    git_oid tree_id;
    git_oid commit_id;
    git_tree* tree = NULL;
    git_signature* signature = NULL;
    int rc = -1;

    if (length == 0U) {
        return -1;
    }
    (void)snprintf(repo_path, capacity, "%satp-impact-test-%d", temp_root, process_id);
    (void)remove_tree(repo_path);

    if (copy_tree(IMPACT_FIXTURE_DIR, repo_path) != 0) {
        return -1;
    }

    git_libgit2_init();
    if (git_repository_init(&repository, repo_path, 0) != 0) {
        goto cleanup;
    }
    if (git_repository_index(&index, repository) != 0) {
        goto cleanup;
    }
    if (git_index_add_all(index, NULL, GIT_INDEX_ADD_DEFAULT, NULL, NULL) != 0) {
        goto cleanup;
    }
    if (git_index_write(index) != 0 || git_index_write_tree(&tree_id, index) != 0) {
        goto cleanup;
    }
    if (git_tree_lookup(&tree, repository, &tree_id) != 0) {
        goto cleanup;
    }
    if (git_signature_new(&signature, "Impact Test", "impact@example.com", 0, 0) != 0) {
        goto cleanup;
    }
    if (git_commit_create_v(&commit_id, repository, "refs/heads/main", signature, signature, NULL,
                            "fixture", tree, 0) != 0) {
        goto cleanup;
    }
    if (git_repository_set_head(repository, "refs/heads/main") != 0) {
        goto cleanup;
    }

    rc = 0;

cleanup:
    git_signature_free(signature);
    git_tree_free(tree);
    git_index_free(index);
    git_repository_free(repository);
    git_libgit2_shutdown();
    return rc;
}

/**
 * 查找指定路径的影响条目
 *
 * @param result 结果
 * @param path 范围路径
 * @return 条目指针，未找到返回 NULL
 */
static ScopeImpact* find_scope(const ImpactResult* result, const char* path) {
    int index;

    for (index = 0; index < result->impact_count; ++index) {
        if (result->impacts[index].scope_path != NULL &&
            strcmp(result->impacts[index].scope_path, path) == 0) {
            return &result->impacts[index];
        }
    }

    return NULL;
}

/**
 * 判断关联文件是否包含指定路径
 *
 * @param impact 影响条目
 * @param path 路径
 * @return 包含返回 1
 */
static int related_contains(const ScopeImpact* impact, const char* path) {
    int index;

    if (impact == NULL || impact->related_files == NULL) {
        return 0;
    }

    for (index = 0; index < impact->related_file_count; ++index) {
        if (strcmp(impact->related_files[index], path) == 0) {
            return 1;
        }
    }

    return 0;
}

/**
 * 测试黄金样本的主链路
 *
 * @param repo_path 仓库路径
 * @return 0 成功
 */
static int test_golden_impact(const char* repo_path) {
    ImpactChangedFile changed[] = {
        {"src/main/java/com/demo/service/UserService.java", NULL, 0, NULL, 0},
        {"include/demo/user.h", NULL, 0, NULL, 0},
        {"app/models/order.py", NULL, 0, NULL, 0},
        {"web/src/api/user.ts", NULL, 0, NULL, 0}
    };
    ImpactResult result = bridge_analyze_impact(7, repo_path, "main", NULL, changed, 4, NULL, NULL);
    ScopeImpact* entry;

    ASSERT_TRUE(result.code == 200, "黄金样本影响分析返回码错误");
    ASSERT_TRUE(result.impact_count > 0, "黄金样本影响条目数应大于零");

    entry = find_scope(&result, "src/main/java/com/demo/service/UserService.java");
    ASSERT_TRUE(entry != NULL, "缺少已变更的 Java 文件条目");
    ASSERT_TRUE(strcmp(entry->scope_type, "backend_service") == 0, "Java 文件范围类型错误");
    ASSERT_TRUE(strcmp(entry->impact_kind, "changed_file") == 0, "Java 文件影响类型错误");
    ASSERT_TRUE(entry->evidence != NULL && strstr(entry->evidence, "变更文件") != NULL,
                "Java 变更依据应包含变更文件说明");
    ASSERT_TRUE(related_contains(entry, "src/main/java/com/demo/api/UserController.java"),
                "缺少 Java 控制器下游依赖");

    entry = find_scope(&result, "include/demo/user.h");
    ASSERT_TRUE(entry != NULL, "缺少已变更的头文件条目");
    ASSERT_TRUE(related_contains(entry, "src/demo/user.c"), "缺少 user.c 下游依赖");
    ASSERT_TRUE(related_contains(entry, "src/demo/main.c"), "缺少 main.c 下游依赖");

    entry = find_scope(&result, "app/models/order.py");
    ASSERT_TRUE(entry != NULL, "缺少已变更的 Python 文件条目");
    ASSERT_TRUE(related_contains(entry, "app/services/order.py"), "缺少 Python 服务下游依赖");

    entry = find_scope(&result, "web/src/api/user.ts");
    ASSERT_TRUE(entry != NULL, "缺少已变更的 TypeScript 文件条目");
    ASSERT_TRUE(related_contains(entry, "web/src/pages/UserView.ts"), "缺少 TypeScript 视图下游依赖");

    ASSERT_TRUE(find_scope(&result, "src/main/java/com/demo/service/UserService.java#saveUser") !=
                    NULL,
                "缺少 Java 符号条目");
    ASSERT_TRUE(find_scope(&result, "include/demo/user.h#user_save") != NULL, "缺少 C 符号条目");
    ASSERT_TRUE(find_scope(&result, "app/models/order.py#Order") != NULL, "缺少 Python 符号条目");
    ASSERT_TRUE(find_scope(&result, "web/src/api/user.ts#fetchUser") != NULL, "缺少 TypeScript 符号条目");
    entry = find_scope(&result, "src/main/java/com/demo/api/UserController.java");
    ASSERT_TRUE(entry != NULL, "缺少一层受影响的控制器");
    ASSERT_TRUE(strcmp(entry->scope_type, "backend_api") == 0, "控制器范围类型错误");
    ASSERT_TRUE(strcmp(entry->impact_kind, "direct_dependent") == 0, "控制器影响类型错误");
    ASSERT_TRUE(entry->evidence != NULL &&
                    strstr(entry->evidence, "导入 com.demo.service.UserService") != NULL,
                "控制器影响依据应包含 UserService 导入关系");
    ASSERT_TRUE(find_scope(&result, "src/test/java/com/demo/api/UserControllerTest.java") != NULL,
                "缺少二层受影响的测试类");

    entry = find_scope(&result, "src/main/java/com/demo/service/UserService.java#saveUser");
    ASSERT_TRUE(entry != NULL, "缺少 Java 符号条目");
    ASSERT_TRUE(strcmp(entry->impact_kind, "symbol") == 0, "Java 符号影响类型错误");
    ASSERT_TRUE(entry->evidence != NULL && strstr(entry->evidence, "声明了") != NULL,
                "Java 符号依据应包含声明说明");

    impact_result_free(&result);
    return 0;
}

/**
 * 测试 Vue 单文件组件链路
 *
 * @param repo_path 仓库路径
 * @return 0 成功
 */
static int test_vue_impact(const char* repo_path) {
    ImpactChangedFile component_changed[] = {
        {"web/src/components/UserRow.vue", NULL, 0, NULL, 0}};
    ImpactChangedFile api_changed[] = {{"web/src/api/user.ts", NULL, 0, NULL, 0}};
    ImpactResult result;
    ScopeImpact* entry;

    /* 组件改动：UserTable 直接依赖，UserView 传递依赖 */
    result = bridge_analyze_impact(7, repo_path, "main", NULL, component_changed, 1, NULL, NULL);
    ASSERT_TRUE(result.code == 200, "Vue 组件影响分析返回码错误");

    entry = find_scope(&result, "web/src/components/UserRow.vue");
    ASSERT_TRUE(entry != NULL, "缺少已变更的 Vue 组件条目");
    ASSERT_TRUE(strcmp(entry->scope_type, "frontend_component") == 0,
                "Vue 组件范围类型错误");
    ASSERT_TRUE(strcmp(entry->impact_kind, "changed_file") == 0, "Vue 变更文件影响类型错误");

    entry = find_scope(&result, "web/src/components/UserTable.vue");
    ASSERT_TRUE(entry != NULL, "缺少一层受影响的 Vue 组件");
    ASSERT_TRUE(strcmp(entry->impact_kind, "direct_dependent") == 0, "Vue 一层依赖影响类型错误");
    ASSERT_TRUE(entry->evidence != NULL && strstr(entry->evidence, "UserRow.vue") != NULL,
                "Vue 一层依赖依据应包含 UserRow.vue");

    /* 前端页面在代码分析阶段解析 Vue Router，范围路径回填为完整路由路径 */
    entry = find_scope(&result, "/home/user-view");
    ASSERT_TRUE(entry != NULL, "缺少二层受影响的 Vue 页面（应按路由路径回填）");
    ASSERT_TRUE(strcmp(entry->scope_type, "frontend_page") == 0, "Vue 页面范围类型错误");
    ASSERT_TRUE(strcmp(entry->impact_kind, "transitive_dependent") == 0,
                "Vue 二层依赖影响类型错误");
    ASSERT_TRUE(entry->evidence != NULL && strstr(entry->evidence, "使用组件 UserTable") !=
                                               NULL,
                "Vue 组件引用依据应包含 UserTable");
    ASSERT_TRUE(entry->evidence != NULL &&
                    strstr(entry->evidence, "web/src/pages/UserView.vue") != NULL,
                "Vue 页面依据应保留源码文件路径");
    ASSERT_TRUE(entry->evidence != NULL && strstr(entry->evidence, "/home/user-view") != NULL,
                "Vue 页面依据应包含前端路由");
    ASSERT_TRUE(find_scope(&result, "web/src/pages/UserView.vue") == NULL,
                "可解析路由的页面范围不应保留 .vue 文件路径");
    impact_result_free(&result);

    /* 别名 import：@/api/user 按唯一后缀解析到 web/src/api/user.ts */
    result = bridge_analyze_impact(7, repo_path, "main", NULL, api_changed, 1, NULL, NULL);
    ASSERT_TRUE(result.code == 200, "Vue 别名导入影响分析返回码错误");

    entry = find_scope(&result, "/home/user-view");
    ASSERT_TRUE(entry != NULL, "缺少别名导入对应的 Vue 页面条目（应按路由路径回填）");
    ASSERT_TRUE(strcmp(entry->impact_kind, "direct_dependent") == 0, "Vue 别名导入影响类型错误");
    ASSERT_TRUE(entry->evidence != NULL && strstr(entry->evidence, "@/api/user") != NULL,
                "Vue 页面依据应包含 @/api/user");

    entry = find_scope(&result, "web/src/components/UserTable.vue");
    ASSERT_TRUE(entry != NULL, "缺少别名导入对应的 Vue 组件条目");
    ASSERT_TRUE(entry->evidence != NULL && strstr(entry->evidence, "@/api/user") != NULL,
                "Vue 组件依据应包含 @/api/user");
    impact_result_free(&result);

    /* 静态导入组件同样解析：Login.vue -> /login */
    {
        ImpactChangedFile login_changed[] = {{"web/src/pages/Login.vue", NULL, 0, NULL, 0}};

        result = bridge_analyze_impact(7, repo_path, "main", NULL, login_changed, 1, NULL, NULL);
        ASSERT_TRUE(result.code == 200, "静态导入页面影响分析返回码错误");
        entry = find_scope(&result, "/login");
        ASSERT_TRUE(entry != NULL, "静态导入页面应按路由路径 /login 回填");
        ASSERT_TRUE(strcmp(entry->scope_type, "frontend_page") == 0,
                    "静态导入页面范围类型错误");
        ASSERT_TRUE(entry->evidence != NULL &&
                        strstr(entry->evidence, "web/src/pages/Login.vue") != NULL,
                    "静态导入页面依据应保留源码路径");
        impact_result_free(&result);
    }

    return 0;
}

/**
 * 测试行号归属与锚点回退
 *
 * @param repo_path 仓库路径
 * @return 0 成功
 */
static int test_line_attribution(const char* repo_path) {
    const int save_user_added[] = {23};
    const int save_user_removed[] = {23};
    const int template_added[] = {2};
    const int format_added[] = {13};
    ImpactChangedFile save_added[] = {
        {"src/main/java/com/demo/service/UserService.java", save_user_added, 1, NULL, 0}};
    ImpactChangedFile save_removed[] = {
        {"src/main/java/com/demo/service/UserService.java", NULL, 0, save_user_removed, 1}};
    ImpactChangedFile vue_function[] = {
        {"web/src/components/UserRow.vue", format_added, 1, NULL, 0}};
    ImpactChangedFile vue_template[] = {
        {"web/src/components/UserRow.vue", template_added, 1, NULL, 0}};
    ImpactResult result;
    ScopeImpact* entry;
    int index;
    int symbol_count;

    /* 只改 saveUser：saveUser 为 changed_symbol，listUsers 与构造方法不出现 */
    result = bridge_analyze_impact(7, repo_path, "main", NULL, save_added, 1, NULL, NULL);
    ASSERT_TRUE(result.code == 200, "行号归属分析返回码错误");
    entry = find_scope(&result, "src/main/java/com/demo/service/UserService.java#saveUser");
    ASSERT_TRUE(entry != NULL, "应保留 saveUser 符号条目");
    ASSERT_TRUE(strcmp(entry->impact_kind, "changed_symbol") == 0, "saveUser 应为 changed_symbol 类型");
    ASSERT_TRUE(entry->evidence != NULL && strstr(entry->evidence, "新增行 23") != NULL,
                "saveUser 依据应包含新增行号");
    ASSERT_TRUE(find_scope(&result, "src/main/java/com/demo/service/UserService.java#listUsers") ==
                    NULL,
                "listUsers 不应出现在本次变更符号中");
    ASSERT_TRUE(find_scope(&result, "src/main/java/com/demo/service/UserService.java#UserService") ==
                    NULL,
                "构造方法不应出现在本次变更符号中");
    impact_result_free(&result);

    /* 删除行是旧树行号：只能降级到所在符号，并在依据中如实标注 */
    result = bridge_analyze_impact(7, repo_path, "main", NULL, save_removed, 1, NULL, NULL);
    ASSERT_TRUE(result.code == 200, "删除行归属分析返回码错误");
    entry = find_scope(&result, "src/main/java/com/demo/service/UserService.java#saveUser");
    ASSERT_TRUE(entry != NULL, "删除行应降级归属到符号");
    ASSERT_TRUE(entry->evidence != NULL && strstr(entry->evidence, "删除行 23") != NULL,
                "删除行依据应包含旧树行号");
    ASSERT_TRUE(entry->evidence != NULL && strstr(entry->evidence, "降级判定") != NULL,
                "删除行依据应标明降级判定");
    impact_result_free(&result);

    /* Vue 函数改动：只出该函数的 changed_symbol，接口不出现 */
    result = bridge_analyze_impact(7, repo_path, "main", NULL, vue_function, 1, NULL, NULL);
    ASSERT_TRUE(result.code == 200, "Vue 函数归属分析返回码错误");
    entry = find_scope(&result, "web/src/components/UserRow.vue#formatName");
    ASSERT_TRUE(entry != NULL, "Vue 函数应生成 changed_symbol 条目");
    ASSERT_TRUE(strcmp(entry->impact_kind, "changed_symbol") == 0,
                "Vue 函数影响类型错误");
    ASSERT_TRUE(find_scope(&result, "web/src/components/UserRow.vue#Props") == NULL,
                "Props 接口不应出现在本次变更符号中");
    impact_result_free(&result);

    /* 模板改动无法归属 JS 符号：文件级 + 明确退化说明 */
    result = bridge_analyze_impact(7, repo_path, "main", NULL, vue_template, 1, NULL, NULL);
    ASSERT_TRUE(result.code == 200, "Vue 模板变更分析返回码错误");
    symbol_count = 0;
    for (index = 0; index < result.impact_count; ++index) {
        static const char symbol_prefix[] = "web/src/components/UserRow.vue#";

        if (result.impacts[index].scope_path != NULL &&
            strncmp(result.impacts[index].scope_path, symbol_prefix,
                    strlen(symbol_prefix)) == 0) {
            ++symbol_count;
        }
    }
    ASSERT_TRUE(symbol_count == 0, "Vue 模板变更不应生成符号条目");
    entry = find_scope(&result, "web/src/components/UserRow.vue");
    ASSERT_TRUE(entry != NULL, "Vue 模板变更应保留文件级条目");
    ASSERT_TRUE(entry->evidence != NULL &&
                    strstr(entry->evidence, "模板或非脚本变更") != NULL,
                "Vue 模板依据应包含非脚本变更说明");
    impact_result_free(&result);

    /* 锚点不一致：明确回退并写入依据与摘要 */
    result = bridge_analyze_impact(7, repo_path, "main",
                                   "0000000000000000000000000000000000000000", save_added, 1,
                                   NULL, NULL);
    ASSERT_TRUE(result.code == 200, "锚点回退分析返回码错误");
    entry = find_scope(&result, "src/main/java/com/demo/service/UserService.java");
    ASSERT_TRUE(entry != NULL, "锚点回退时应保留文件级条目");
    ASSERT_TRUE(entry->evidence != NULL && strstr(entry->evidence, "锚点回退") != NULL,
                "变更依据应包含锚点回退说明");
    ASSERT_TRUE(result.message != NULL && strstr(result.message, "锚点回退") != NULL,
                "分析摘要应包含锚点回退说明");
    impact_result_free(&result);

    return 0;
}

/**
 * 测试错误与不支持场景
 *
 * @param repo_path 仓库路径
 * @return 0 成功
 */
static int test_error_paths(const char* repo_path) {
    ImpactChangedFile unsupported[] = {{"README.md", NULL, 0, NULL, 0}};
    ImpactChangedFile changed[] = {{"src/demo/user.c", NULL, 0, NULL, 0}};
    ImpactResult result;

    result = bridge_analyze_impact(7, repo_path, "main", NULL, unsupported, 1, NULL, NULL);
    ASSERT_TRUE(result.code == 501, "不支持的语言应返回 501");
    ASSERT_TRUE(result.message != NULL && strstr(result.message, "支持") != NULL,
                "错误消息应列出支持的语言");
    impact_result_free(&result);

    result = bridge_analyze_impact(7, repo_path, "main", NULL, NULL, 0, NULL, NULL);
    ASSERT_TRUE(result.code == 400, "空变更文件列表应返回 400");
    impact_result_free(&result);

    result = bridge_analyze_impact(7, "F:/atp-nonexistent-repository", "main", NULL, changed, 1,
                                   NULL, NULL);
    ASSERT_TRUE(result.code >= 400 && result.code != 501, "不可达仓库应返回明确错误码");
    impact_result_free(&result);

    /* 结束提交不存在时回退分支解析，避免历史区间分析直接失败 */
    result = bridge_analyze_impact(7, repo_path, "main", "0000000000000000000000000000000000000000",
                                   changed, 1, NULL, NULL);
    ASSERT_TRUE(result.code == 200, "未知结束提交应回退到分支解析");
    impact_result_free(&result);

    return 0;
}

/**
 * 测试入口
 *
 * @return 0 成功
 */
int main(void) {
    char repo_path[1024];

    if (create_sample_repository(repo_path, sizeof(repo_path)) != 0) {
        fprintf(stderr, "创建样本仓库失败\n");
        return 1;
    }

    if (test_golden_impact(repo_path) != 0) {
        (void)remove_tree(repo_path);
        return 1;
    }
    if (test_vue_impact(repo_path) != 0) {
        (void)remove_tree(repo_path);
        return 1;
    }
    if (test_line_attribution(repo_path) != 0) {
        (void)remove_tree(repo_path);
        return 1;
    }
    if (test_error_paths(repo_path) != 0) {
        (void)remove_tree(repo_path);
        return 1;
    }

    (void)remove_tree(repo_path);
    printf("test_impact_analyzer：全部通过\n");
    return 0;
}
