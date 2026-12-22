/**
 * @file engine_string.h
 * 引擎内部通用字符串工具
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_COMMON_STRING_ENGINE_STRING_H
#define ATP_ENGINE_COMMON_STRING_ENGINE_STRING_H

#include <stddef.h>

#include "../engine_constants.h"

#ifdef __cplusplus
extern "C" {
#endif

/** URL 掩码输出缓冲区建议大小 */
#define ATP_URL_MASK_BUFFER_SIZE ATP_BUFFER_SIZE_SMALL

/** 子串查找未找到标记 */
#define ATP_STRING_NOT_FOUND ((size_t)-1)

/**
 * 复制字符串
 *
 * @param value 源字符串，可为 NULL
 * @return 新字符串，失败或源为 NULL 时返回 NULL；调用方负责释放
 */
char* atp_strdup(const char* value);

/**
 * 复制字符串并限制最大保留长度
 *
 * @param value 源字符串，可为 NULL
 * @param max_length 最大保留字符数
 * @return 新字符串，失败或源为 NULL 时返回 NULL；调用方负责释放
 */
char* atp_strdup_limited(const char* value, size_t max_length);

/**
 * 判断字符串是否以指定前缀开头
 *
 * @param value 待检查字符串
 * @param prefix 前缀
 * @return 匹配返回 1，否则返回 0；空前缀视为匹配
 */
int atp_starts_with(const char* value, const char* prefix);

/**
 * 掩码文本中 URL 的用户信息段
 * <p>
 * 把 scheme://user:token@host 中的 user:token 替换为 ***，保留 host 与路径，
 * 避免凭据随错误消息进入日志。无凭据的 URL 与普通文本原样输出。
 * </p>
 *
 * @param text 原始文本，可为 NULL
 * @param buffer 输出缓冲区
 * @param size 缓冲区大小
 * @return 输出缓冲区；text 为 NULL 时返回空串
 */
const char* atp_mask_url_credentials(const char* text, char* buffer, size_t size);

/**
 * ASCII 忽略大小写比较指定长度的字符串
 *
 * @param left 左值
 * @param right 右值
 * @param length 比较长度
 * @return 相同返回 1，否则返回 0
 */
int atp_equals_ignore_case(const char* left, const char* right, size_t length);

/**
 * ASCII 忽略大小写查找子串
 *
 * @param source 源码
 * @param length 源码长度
 * @param start 起始偏移
 * @param needle_lower 小写子串（调用方保证为小写）
 * @return 命中偏移，未找到返回 ATP_STRING_NOT_FOUND
 */
size_t atp_find_ignore_case(const char* source, size_t length, size_t start,
                            const char* needle_lower);

/**
 * 统计区间内换行符数量
 *
 * @param source 源码
 * @param start 起始偏移（含）
 * @param end 结束偏移（不含）
 * @return 换行数量
 */
size_t atp_count_lines(const char* source, size_t start, size_t end);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_COMMON_STRING_ENGINE_STRING_H */
