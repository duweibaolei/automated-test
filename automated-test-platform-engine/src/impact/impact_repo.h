/**
 * @file impact_repo.h
 * 影响分析仓库访问
 * <p>
 * 只负责克隆仓库、解析分支树、枚举支持的文件路径并按路径读取 blob；
 * 不做源码解析与影响计算。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_REPO_H
#define ATP_ENGINE_IMPACT_REPO_H

#include <stddef.h>

#include "impact_path_index.h"

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 仓库句柄（不透明）
 */
typedef struct ImpactRepo ImpactRepo;

/**
 * 打开仓库并枚举支持的文件
 *
 * @param repo_url 仓库地址（可为本地路径）
 * @param branch 分支名称（可为 NULL）
 * @param end_commit 结束提交（可为 NULL，作为优先修订）
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param repo_id 仓库 ID
 * @param out 输出句柄
 * @param out_code 输出错误码
 * @param out_message 输出错误消息
 * @return 0 成功，非 0 失败
 */
int impact_repo_open(const char* repo_url, const char* branch, const char* end_commit,
                     const char* credential_type, const char* credential_key, long long repo_id,
                     ImpactRepo** out, int* out_code, const char** out_message);

/**
 * 关闭仓库
 *
 * @param repo 仓库句柄
 */
void impact_repo_close(ImpactRepo* repo);

/**
 * 读取文件路径索引
 *
 * @param repo 仓库句柄
 * @return 路径索引（内部存储）
 */
const ImpactPathIndex* impact_repo_paths(const ImpactRepo* repo);

/**
 * 判断 end_commit 锚点是否回退
 *
 * @param repo 仓库句柄
 * @return 回退返回 1
 */
int impact_repo_anchor_fallback(const ImpactRepo* repo);

/**
 * 读取实际解析到的修订
 *
 * @param repo 仓库句柄
 * @return 修订字符串，未知返回空串
 */
const char* impact_repo_resolved_revision(const ImpactRepo* repo);

/**
 * 按路径读取文件内容
 *
 * @param repo 仓库句柄
 * @param path 仓库相对路径
 * @param out_content 输出内容（调用方 free）
 * @param out_size 输出大小
 * @return 0 成功，-1 文件不存在、非文本或超出大小上限
 */
int impact_repo_read_file(ImpactRepo* repo, const char* path, char** out_content,
                          size_t* out_size);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_REPO_H */
