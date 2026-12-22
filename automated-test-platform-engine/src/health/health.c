/**
 * @file health.c
 * 健康检查模块实现
 * <p>
 * 反映编译期能力与运行期临时目录可用性，避免「服务健康但功能全废」。
 * </p>
 *
 * @Author ByDWL
 */

#include "engine_version.h"
#include "health.h"

#include <stdio.h>
#include <stdlib.h>
#include "common/engine_platform.h"
#include "common/engine_constants.h"

#if defined(_WIN32)
#include <process.h>
#include <windows.h>
#else
#include <unistd.h>
#endif

/** 健康原因：正常（静态字符串） */
static const char HEALTH_REASON_OK[] = "";

#if !defined(ATP_HAVE_LIBGIT2)
/** 健康原因：未编译 libgit2（静态字符串） */
static const char HEALTH_REASON_NO_LIBGIT2[] = "引擎未启用 libgit2，差异与影响分析不可用";
#endif

/** 健康原因：临时目录不可写（静态字符串） */
static const char HEALTH_REASON_TEMP_DIR[] = "临时目录不可写，仓库克隆与差异计算将失败";

/**
 * 检查临时目录是否可写
 *
 * @return 1 可写，0 不可写
 */
static int health_temp_dir_writable(void) {
    char base[ATP_BUFFER_SIZE_SMALL];
    char probe[ATP_BUFFER_SIZE_LARGE];
    int written;
    long process_id;

#if defined(_WIN32)
    const DWORD length = GetTempPathA((DWORD)sizeof(base), base);

    if (length == 0 || length >= (DWORD)sizeof(base)) {
        return 0;
    }
    process_id = (long)_getpid();
    written = snprintf(probe, sizeof(probe), "%s" ATP_TEMP_DIR_HEALTH_FMT, base, process_id);
#else
    const char* environment = getenv(ATP_ENGINE_ENV_TMPDIR);

    if (environment != NULL && environment[0] != '\0') {
        written = snprintf(base, sizeof(base), "%s", environment);
    } else {
        written = snprintf(base, sizeof(base), "%s", ATP_ENGINE_DEFAULT_TEMP_DIR);
    }
    if (written < 0 || (size_t)written >= sizeof(base)) {
        return 0;
    }
    process_id = (long)getpid();
    written = snprintf(probe, sizeof(probe), "%s/" ATP_TEMP_DIR_HEALTH_FMT, base, process_id);
#endif

    if (written < 0 || (size_t)written >= sizeof(probe)) {
        return 0;
    }
#if defined(_WIN32)
    {
        HANDLE handle = CreateFileA(probe, GENERIC_WRITE, 0, NULL, CREATE_ALWAYS,
                                    FILE_ATTRIBUTE_NORMAL, NULL);

        if (handle == INVALID_HANDLE_VALUE) {
            return 0;
        }
        CloseHandle(handle);
    }
    (void)DeleteFileA(probe);
#else
    {
        FILE* file = fopen(probe, "wb");

        if (file == NULL) {
            return 0;
        }
        fclose(file);
    }
    (void)remove(probe);
#endif
    return 1;
}

/**
 * 引擎健康检查
 *
 * @return 健康检查结果
 */
HealthResult engine_health_check(void) {
    HealthResult result;

    result.healthy = 1;
    result.version = ATP_ENGINE_VERSION;
    result.reason = HEALTH_REASON_OK;

#if !defined(ATP_HAVE_LIBGIT2)
    result.healthy = 0;
    result.reason = HEALTH_REASON_NO_LIBGIT2;
#else
    if (!health_temp_dir_writable()) {
        result.healthy = 0;
        result.reason = HEALTH_REASON_TEMP_DIR;
    }
#endif

    return result;
}
