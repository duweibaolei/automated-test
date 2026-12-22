/**
 * @file impact_error.c
 * 影响分析错误构造实现
 *
 * @Author ByDWL
 */

#include "impact_error.h"

#include "common/error/engine_error.h"

#include <stdarg.h>

/**
 * 格式化错误消息到线程局部缓冲区
 *
 * @param format 格式串
 * @return 缓冲区指针
 */
const char* impact_set_error(const char* format, ...) {
    va_list args;
    const char* message;

    va_start(args, format);
    message = engine_vset_error(format, args);
    va_end(args);
    return message;
}

/**
 * 构造错误结果
 *
 * @param code 错误码
 * @param message 消息
 * @return 影响分析结果
 */
ImpactResult impact_make_error(int code, const char* message) {
    ImpactResult result;

    result.code = code;
    result.message = message;
    result.impact_count = 0;
    result.impacts = NULL;

    return result;
}
