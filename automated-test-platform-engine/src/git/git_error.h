/**
 * @file git_error.h
 * libgit2 共享错误描述与仓库访问错误映射。
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_GIT_ERROR_H
#define ATP_ENGINE_GIT_ERROR_H

// 未启用 libgit2 时不提供实现与声明
#if defined(ATP_HAVE_LIBGIT2)

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 格式化错误消息到线程局部缓冲区
 *
 * @param format 格式串
 * @return 缓冲区指针
 */
const char* git_set_error(const char* format, ...);

/**
 * 读取 libgit2 最近一次错误描述
 *
 * @return 错误描述
 */
const char* git_last_error_detail(void);

/**
 * 把克隆或仓库访问失败映射为通用结果码
 *
 * @param git_result libgit2 调用返回码
 * @param error_class libgit2 错误类别
 * @param detail 错误描述
 * @return 401 表示凭证失败，502 表示仓库不可达
 */
int git_error_map_clone(int git_result, int error_class, const char* detail);

#ifdef __cplusplus
}
#endif

#endif /* ATP_HAVE_LIBGIT2 */

#endif /* ATP_ENGINE_GIT_ERROR_H */
