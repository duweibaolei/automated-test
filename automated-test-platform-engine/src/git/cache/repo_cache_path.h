/**
 * @file repo_cache_path.h
 * 仓库缓存路径、配置与标记辅助接口
 * <p>
 * 只负责缓存目录计算、开关与 TTL 读取、目录判断、原子改名和刷新标记读写，
 * 不涉及克隆、拉取与仓库句柄生命周期。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_GIT_CACHE_REPO_CACHE_PATH_H
#define ATP_ENGINE_GIT_CACHE_REPO_CACHE_PATH_H

#if defined(ATP_HAVE_LIBGIT2)

#include <stddef.h>

#include "git/cache/repo_cache.h"

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 读取当前毫秒时间戳
 *
 * @return 毫秒时间戳
 */
long long repo_cache_now_ms(void);

/**
 * 判断缓存开关是否启用
 *
 * @return 1 启用，0 关闭
 */
int repo_cache_enabled(void);

/**
 * 读取缓存刷新间隔
 *
 * @return 秒数
 */
int repo_cache_ttl_seconds(void);

/**
 * 计算缓存目录路径并确保缓存根目录存在
 *
 * @param repo_url 仓库地址
 * @param credential_type 凭证类型
 * @param credential_key 凭证内容
 * @param buffer 输出缓冲区
 * @param size 缓冲区大小
 * @return 0 成功，-1 失败
 */
int repo_cache_path(const char* repo_url, const char* credential_type,
                    const char* credential_key, char* buffer, size_t size);

/**
 * 判断路径是否为已存在目录
 *
 * @param path 路径
 * @return 1 是，0 否
 */
int repo_cache_directory_exists(const char* path);

/**
 * 原子改名：目标已存在时失败
 *
 * @param source 源路径
 * @param destination 目标路径
 * @return 0 成功，-1 失败
 */
int repo_cache_rename(const char* source, const char* destination);

/**
 * 判断拉取标记是否仍在有效期内
 *
 * @param cache_path 缓存目录
 * @param ttl_seconds 有效期
 * @return 1 新鲜，0 需要拉取
 */
int repo_cache_marker_fresh(const char* cache_path, int ttl_seconds);

/**
 * 刷新拉取标记
 *
 * @param cache_path 缓存目录
 */
void repo_cache_touch_marker(const char* cache_path);

#ifdef __cplusplus
}
#endif

#endif /* ATP_HAVE_LIBGIT2 */

#endif /* ATP_ENGINE_GIT_CACHE_REPO_CACHE_PATH_H */
