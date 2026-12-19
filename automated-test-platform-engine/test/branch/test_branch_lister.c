/**
 * @file test_branch_lister.c
 * 远端分支枚举测试
 *
 * 校验未启用 libgit2 的降级码、必填参数校验，
 * 并在设置 ATP_BRANCH_TEST_REMOTE_URL 时联网枚举真实远端分支。
 *
 * @Author ByDWL
 */

#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "branch_lister.h"
#include "result_free.h"

/** 简单断言宏 */
#define ASSERT_EQ(a, b) do { \
    if ((a) != (b)) { \
        fprintf(stderr, "断言失败：%s == %s（第 %d 行）\n", #a, #b, __LINE__); \
        return 1; \
    } \
} while (0)

/**
 * 测试入口
 *
 * @return 0 全部通过
 */
int main(void) {
#if defined(ATP_HAVE_LIBGIT2)
    BranchListResult result;
    const char* remote_url;
    const char* credential_type;
    const char* credential_key;
    int default_count = 0;

    /* ==================== 测试1: 必填参数校验 ==================== */
    result = branch_lister_list(NULL, NULL, NULL);
    ASSERT_EQ(result.code, 400);
    ASSERT_EQ(result.branch_count, 0);
    ASSERT_EQ(result.branches == NULL, 1);
    branch_list_result_free(&result);

    /* ==================== 测试2: 可选远端枚举 ==================== */
    remote_url = getenv("ATP_BRANCH_TEST_REMOTE_URL");
    if (remote_url == NULL || remote_url[0] == '\0') {
        // 未配置远端时以 77 退出，由 ctest SKIP_RETURN_CODE 标记为跳过而不是通过
        printf("test_branch_lister：远端用例跳过（未设置 ATP_BRANCH_TEST_REMOTE_URL）\n");
        return 77;
    }

    credential_type = getenv("ATP_BRANCH_TEST_CREDENTIAL_TYPE");
    credential_key = getenv("ATP_BRANCH_TEST_CREDENTIAL_KEY");

    result = branch_lister_list(remote_url, credential_type, credential_key);
    if (result.code != 200) {
        fprintf(stderr, "远端分支枚举失败：code=%d，message=%s\n",
                result.code, result.message != NULL ? result.message : "（空）");
        branch_list_result_free(&result);
        return 1;
    }

    ASSERT_EQ(result.branch_count > 0, 1);
    for (int index = 0; index < result.branch_count; ++index) {
        ASSERT_EQ(result.branches[index].name != NULL, 1);
        ASSERT_EQ(result.branches[index].name[0] != '\0', 1);
        if (result.branches[index].is_default != 0) {
            default_count += 1;
        }
    }
    /* 默认分支最多一个，且排序后位于首位 */
    ASSERT_EQ(default_count <= 1, 1);
    if (default_count == 1) {
        ASSERT_EQ(result.branches[0].is_default, 1);
    }

    printf("test_branch_lister：远端分支数=%d，默认分支数=%d\n",
           result.branch_count, default_count);
    branch_list_result_free(&result);
#else
    BranchListResult result = branch_lister_list("https://example.com/repo.git", NULL, NULL);

    /* ==================== 测试1: 未启用 libgit2 返回 501 ==================== */
    ASSERT_EQ(result.code, 501);
    ASSERT_EQ(result.branch_count, 0);
    ASSERT_EQ(result.branches == NULL, 1);
    branch_list_result_free(&result);
#endif

    printf("test_branch_lister：全部通过\n");
    return 0;
}
