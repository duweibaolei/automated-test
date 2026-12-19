/**
 * @file test_result_free.c
 * 结果内存释放工具测试
 *
 * 验证嵌套内存释放、重复释放、NULL 安全与计数归零。
 *
 * @Author ByDWL
 */

#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "result_free.h"

/** 简单断言宏 */
#define ASSERT_EQ(a, b) do { \
    if ((a) != (b)) { \
        fprintf(stderr, "断言失败：%s == %s（第 %d 行）\n", #a, #b, __LINE__); \
        return 1; \
    } \
} while (0)

/**
 * 复制字符串到堆内存
 *
 * @param text 源字符串
 * @return 堆内存字符串
 */
static char* alloc_string(const char* text) {
    const size_t length = strlen(text) + 1;
    char* copy = (char*)malloc(length);
    if (copy != NULL) {
        memcpy(copy, text, length);
    }
    return copy;
}

/**
 * 测试入口
 *
 * @return 0 全部通过
 */
int main(void) {
    /* ==================== 测试1: 释放嵌套 Diff 内存 ==================== */
    DiffResult diff_result;
    diff_result.code = 200;
    diff_result.message = "test";
    diff_result.file_diff_count = 1;
    diff_result.file_diffs = (FileDiff*)malloc(sizeof(FileDiff));

    ASSERT_EQ(diff_result.file_diffs == NULL, 0);
    diff_result.file_diffs[0].file_path = alloc_string("src/main.java");
    diff_result.file_diffs[0].change_type = alloc_string("modified");
    diff_result.file_diffs[0].additions = 1;
    diff_result.file_diffs[0].deletions = 0;
    diff_result.file_diffs[0].changed_lines = (int*)malloc(sizeof(int));
    ASSERT_EQ(diff_result.file_diffs[0].changed_lines == NULL, 0);
    diff_result.file_diffs[0].changed_lines[0] = 10;
    diff_result.file_diffs[0].changed_line_count = 1;
    diff_result.file_diffs[0].added_lines = NULL;
    diff_result.file_diffs[0].added_line_count = 0;
    diff_result.file_diffs[0].removed_lines = NULL;
    diff_result.file_diffs[0].removed_line_count = 0;
    diff_result.file_diffs[0].patch = alloc_string("@@ -1 +1 @@\n-old\n+new\n");
    diff_result.file_diffs[0].patch_length = (int)strlen(diff_result.file_diffs[0].patch);
    diff_result.file_diffs[0].patch_truncated = 0;
    diff_result.patch_truncated = 0;

    diff_result_free(&diff_result);
    ASSERT_EQ(diff_result.file_diffs, NULL);
    ASSERT_EQ(diff_result.file_diff_count, 0);

    /* ==================== 测试2: 幂等与 NULL 安全 ==================== */
    diff_result_free(&diff_result);
    diff_result_free(NULL);

    /* ==================== 测试3: 释放嵌套 Impact 内存 ==================== */
    ImpactResult impact_result;
    impact_result.code = 200;
    impact_result.message = "test";
    impact_result.impact_count = 1;
    /* 零初始化，避免未赋值的 impact_kind/evidence 被释放成野指针 */
    impact_result.impacts = (ScopeImpact*)calloc(1, sizeof(ScopeImpact));

    ASSERT_EQ(impact_result.impacts == NULL, 0);
    impact_result.impacts[0].scope_type = alloc_string("backend_api");
    impact_result.impacts[0].scope_name = alloc_string("UserController");
    impact_result.impacts[0].scope_path = alloc_string("src/main/java");
    impact_result.impacts[0].related_file_count = 1;
    impact_result.impacts[0].related_files = (char**)malloc(sizeof(char*));
    ASSERT_EQ(impact_result.impacts[0].related_files == NULL, 0);
    impact_result.impacts[0].related_files[0] = alloc_string("UserController.java");

    impact_result_free(&impact_result);
    ASSERT_EQ(impact_result.impacts, NULL);
    ASSERT_EQ(impact_result.impact_count, 0);

    impact_result_free(&impact_result);
    impact_result_free(NULL);

    /* ==================== 测试4: 释放分支枚举内存 ==================== */
    BranchListResult branch_result;
    branch_result.code = 200;
    branch_result.message = "test";
    branch_result.branch_count = 2;
    branch_result.branches = (BranchInfo*)calloc(2, sizeof(BranchInfo));

    ASSERT_EQ(branch_result.branches == NULL, 0);
    branch_result.branches[0].name = alloc_string("main");
    branch_result.branches[0].is_default = 1;
    branch_result.branches[1].name = alloc_string("feature/x");
    branch_result.branches[1].is_default = 0;

    branch_list_result_free(&branch_result);
    ASSERT_EQ(branch_result.branches, NULL);
    ASSERT_EQ(branch_result.branch_count, 0);
    ASSERT_EQ(branch_result.message, NULL);

    branch_list_result_free(&branch_result);
    branch_list_result_free(NULL);

    printf("test_result_free：全部通过\n");
    return 0;
}
