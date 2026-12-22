/**
 * @file engine_error.c
 * 引擎公共线程局部错误消息实现
 *
 * @Author ByDWL
 */

#include "common/error/engine_error.h"

#include <stdio.h>

#include "common/engine_constants.h"
#include "common/engine_platform.h"

/** 线程局部错误消息缓冲区 */
static ATP_THREAD_LOCAL char g_engine_error_buffer[ATP_BUFFER_SIZE_SMALL];

/**
 * 使用可变参数列表格式化错误消息
 *
 * @param format 格式串
 * @param args 可变参数列表
 * @return 线程局部缓冲区指针
 */
const char* engine_vset_error(const char* format, va_list args) {
    if (format == NULL) {
        g_engine_error_buffer[0] = '\0';
        return g_engine_error_buffer;
    }
    (void)vsnprintf(g_engine_error_buffer, sizeof(g_engine_error_buffer), format, args);
    g_engine_error_buffer[sizeof(g_engine_error_buffer) - 1] = '\0';
    return g_engine_error_buffer;
}

/**
 * 格式化错误消息到线程局部缓冲区
 *
 * @param format 格式串
 * @return 线程局部缓冲区指针
 */
const char* engine_set_error(const char* format, ...) {
    va_list args;
    const char* message;

    va_start(args, format);
    message = engine_vset_error(format, args);
    va_end(args);
    return message;
}
