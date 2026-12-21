/**
 * @file diff_temp_dir.h
 * Diff 模块临时目录管理（内部头文件）
 * <p>
 * 只负责为 diff 计算生成唯一临时目录路径并递归删除，不感知 diff 业务。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_DIFF_TEMP_DIR_H
#define ATP_ENGINE_DIFF_TEMP_DIR_H

#include <stddef.h>
#include "../common/engine_constants.h"

#ifdef __cplusplus
extern "C" {
#endif

/** 临时路径缓冲区大小 */
#define DIFF_TEMP_PATH_SIZE ATP_BUFFER_SIZE_MEDIUM

/**
 * 生成唯一临时目录路径
 *
 * @param buffer 输出缓冲区
 * @param size 缓冲区大小
 * @param repo_id 仓库 ID
 * @return 0 成功，-1 失败
 */
int diff_temp_dir_create(char* buffer, size_t size, long long repo_id);

/**
 * 递归删除目录树
 *
 * @param path 目录路径，空指针或空串视为无操作
 * @return 0 成功（或无需删除），-1 存在无法删除的项
 */
int diff_temp_dir_remove(const char* path);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_DIFF_TEMP_DIR_H */
