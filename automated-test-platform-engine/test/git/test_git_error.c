/**
 * @file test_git_error.c
 * 仓库访问错误分类测试
 * <p>
 * 断言凭证失败与网络不可达的判定口径，重点防止 URL 路径含 author/oauth
 * 等普通片段时被误判为凭证失败。
 * </p>
 *
 * @Author ByDWL
 */

#include "git/git_error.h"

#include <stdio.h>

#include <git2.h>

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
    // 凭证类返回码直接判定为 401
    ASSERT_EQ(git_error_map_clone(GIT_EAUTH, GIT_ERROR_NONE, ""), 401);
    // 网络类别判定为 502
    ASSERT_EQ(git_error_map_clone(GIT_ERROR, GIT_ERROR_NET, "connection refused"), 502);
    // 路径含 author/oauth 片段不得被误判为凭证失败
    ASSERT_EQ(git_error_map_clone(
                  GIT_ERROR,
                  GIT_ERROR_NONE,
                  "failed to connect: https://host/author-service/repo.git"),
              502);
    ASSERT_EQ(git_error_map_clone(
                  GIT_ERROR,
                  GIT_ERROR_NONE,
                  "failed to connect: https://host/oauth/login/repo.git"),
              502);
    // 明确的认证文案仍归为 401
    ASSERT_EQ(git_error_map_clone(
                  GIT_ERROR,
                  GIT_ERROR_NONE,
                  "authentication required but no callback set"),
              401);
    ASSERT_EQ(git_error_map_clone(GIT_ERROR, GIT_ERROR_NONE, "HTTP 403 Forbidden"), 401);

    printf("test_git_error：全部通过\n");
    return 0;
}
