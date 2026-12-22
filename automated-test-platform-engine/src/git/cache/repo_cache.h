/**
 * @file repo_cache.h
 * 仓库克隆缓存（内部头文件）
 * <p>
 * 按 repo_url + 凭证摘要缓存 bare 仓库目录，命中时只做增量拉取，
 * 使同一仓库的 diff 与影响分析共享同一次克隆。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_GIT_REPO_CACHE_H
#define ATP_ENGINE_GIT_REPO_CACHE_H

#if defined(ATP_HAVE_LIBGIT2)

#include <git2.h>

#include "../../common/engine_constants.h"

#ifdef __cplusplus
extern "C" {
#endif

/** 缓存路径缓冲区大小 */
#define REPO_CACHE_PATH_SIZE ATP_BUFFER_SIZE_MEDIUM

/**
 * 仓库打开结果
 */
typedef struct {
    git_repository* repository;             /**< 已打开的 bare 仓库，由调用方通过 repo_cache_close 关闭 */
    char path[REPO_CACHE_PATH_SIZE];        /**< 仓库所在目录 */
    int cached;                             /**< 1 表示使用缓存目录（不得删除），0 表示请求独占临时目录 */
    int cloned;                             /**< 1 表示本次真正执行了克隆，0 表示复用缓存 */
    long long elapsed_ms;                   /**< 准备耗时（克隆或拉取） */
} RepoCacheResult;

/**
 * 打开仓库：命中缓存时增量拉取，未命中时克隆并落入缓存
 *
 * @param repo_url 仓库地址
 * @param credential_type 凭证类型
 * @param credential_key 凭证内容
 * @param repo_id 仓库 ID（用于未启用缓存时的临时目录命名）
 * @param out 输出结果
 * @return 0 成功，-1 失败（失败原因由 libgit2 最近错误给出）
 */
int repo_cache_open(const char* repo_url, const char* credential_type,
                    const char* credential_key, long long repo_id,
                    RepoCacheResult* out);

/**
 * 关闭仓库句柄；缓存目录由后续请求复用，不在此删除
 *
 * @param result 打开结果
 */
void repo_cache_close(RepoCacheResult* result);

#ifdef __cplusplus
}
#endif

#endif /* ATP_HAVE_LIBGIT2 */

#endif /* ATP_ENGINE_GIT_REPO_CACHE_H */
