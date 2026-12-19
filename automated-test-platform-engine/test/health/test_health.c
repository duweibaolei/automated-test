/**
 * @file test_health.c
 * 健康检查单元测试
 * <p>
 * 按编译期能力断言健康状态，并在非 root 环境验证临时目录不可写时降级。
 * </p>
 *
 * @Author ByDWL
 */

#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "health.h"

#if !defined(_WIN32)
#include <sys/stat.h>
#include <unistd.h>
#endif

/** 简单断言宏 */
#define ASSERT_EQ(a, b) do { \
    if ((a) != (b)) { \
        fprintf(stderr, "断言失败：%s == %s（第 %d 行）\n", #a, #b, __LINE__); \
        return 1; \
    } \
} while (0)

/**
 * 验证编译期能力对应的健康状态
 *
 * @return 0 通过，1 失败
 */
static int assert_compile_time_state(void) {
    HealthResult health = engine_health_check();

    ASSERT_EQ(health.version == NULL, 0);
    ASSERT_EQ(health.version[0] == '\0', 0);
    ASSERT_EQ(health.reason == NULL, 0);

#if defined(ATP_HAVE_LIBGIT2)
    ASSERT_EQ(health.healthy, 1);
    ASSERT_EQ(health.reason[0] == '\0', 1);
#else
    ASSERT_EQ(health.healthy, 0);
    ASSERT_EQ(health.reason[0] == '\0', 0);
#endif

    return 0;
}

/**
 * 验证临时目录不可写时健康检查失败
 *
 * @return 0 通过或跳过，1 失败
 */
static int assert_temp_dir_readonly(void) {
#if defined(_WIN32)
    // Windows 下无法用 chmod 构造只读临时目录，跳过
    return 0;
#else
    char directory[] = "/tmp/atp-health-ro-XXXXXX";
    HealthResult health;
    const char* previous = getenv("TMPDIR");
    char saved[512];
    int has_saved = 0;

    // root 会忽略目录权限，无法构造不可写场景
    if (geteuid() == 0) {
        printf("test_health：以 root 运行，跳过只读临时目录用例\n");
        return 0;
    }
    if (mkdtemp(directory) == NULL) {
        fprintf(stderr, "断言失败：只读目录创建失败\n");
        return 1;
    }
    if (previous != NULL && strlen(previous) < sizeof(saved)) {
        memcpy(saved, previous, strlen(previous) + 1);
        has_saved = 1;
    }
    if (chmod(directory, 0500) != 0 || setenv("TMPDIR", directory, 1) != 0) {
        chmod(directory, 0700);
        rmdir(directory);
        return 1;
    }

    health = engine_health_check();

    chmod(directory, 0700);
    rmdir(directory);
    if (has_saved) {
        setenv("TMPDIR", saved, 1);
    } else {
        unsetenv("TMPDIR");
    }

    ASSERT_EQ(health.healthy, 0);
    ASSERT_EQ(health.reason[0] == '\0', 0);
    return 0;
#endif
}

/**
 * 测试入口
 *
 * @return 0 全部通过
 */
int main(void) {
    HealthResult health;

    if (assert_compile_time_state() != 0) {
        return 1;
    }
    if (assert_temp_dir_readonly() != 0) {
        return 1;
    }

    health = engine_health_check();
    printf("test_health：全部通过（版本=%s，健康=%d）\n", health.version, health.healthy);
    return 0;
}
