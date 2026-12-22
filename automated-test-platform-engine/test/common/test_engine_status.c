/**
 * @file test_engine_status.c
 * 引擎结果码口径测试
 * <p>
 * 断言不可处理修订使用枚举内的 422，不再出现散落的字面量。
 * </p>
 *
 * @Author ByDWL
 */

#include "common/engine_status.h"
#include "types/cancel_types.h"

#include <stdio.h>

#define ASSERT_EQ(a, b) do { \
    if ((a) != (b)) { \
        fprintf(stderr, "断言失败：%s == %s（第 %d 行）\n", #a, #b, __LINE__); \
        return 1; \
    } \
} while (0)

/** 取消回调替身：始终返回已取消 */
static int always_cancelled(void* user) {
    (void)user;
    return 1;
}

/** 取消回调替身：始终返回未取消 */
static int never_cancelled(void* user) {
    (void)user;
    return 0;
}

/**
 * 测试入口
 *
 * @return 0 全部通过
 */
int main(void) {
    AtpCancelToken cancelled_token;
    AtpCancelToken active_token;
    const int expected_422 = 422;
    const int expected_499 = 499;
    const int expected_401 = 401;
    const int expected_404 = 404;
    const int expected_502 = 502;
    const int expected_501 = 501;

    ASSERT_EQ(ENGINE_UNPROCESSABLE_ENTITY, expected_422);
    ASSERT_EQ(ENGINE_REQUEST_CANCELLED, expected_499);
    ASSERT_EQ(ENGINE_UNAUTHORIZED, expected_401);
    ASSERT_EQ(ENGINE_NOT_FOUND, expected_404);
    ASSERT_EQ(ENGINE_BAD_GATEWAY, expected_502);
    ASSERT_EQ(ENGINE_NOT_IMPLEMENTED, expected_501);

    cancelled_token.check = always_cancelled;
    cancelled_token.user = NULL;
    active_token.check = never_cancelled;
    active_token.user = NULL;

    ASSERT_EQ(atp_cancel_requested(&cancelled_token), 1);
    ASSERT_EQ(atp_cancel_requested(&active_token), 0);
    ASSERT_EQ(atp_cancel_requested(NULL), 0);

    printf("test_engine_status：全部通过\n");
    return 0;
}
