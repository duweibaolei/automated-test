/**
 * @file engine_temp_dir.h
 * 引擎公共临时目录工具接口
 * <p>
 * 只负责生成请求独占的临时目录路径与递归删除，不包含 diff、impact 或 Git 业务；
 * 由业务模块与仓库缓存共同复用，避免模块之间反向依赖。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_COMMON_FS_ENGINE_TEMP_DIR_H
#define ATP_ENGINE_COMMON_FS_ENGINE_TEMP_DIR_H

#include <stddef.h>

#include "../engine_constants.h"

#ifdef __cplusplus
extern "C" {
#endif

/** 临时路径缓冲区大小 */
#define ENGINE_TEMP_PATH_SIZE ATP_BUFFER_SIZE_MEDIUM

/**
 * 生成唯一临时目录路径
 *
 * @param buffer 输出缓冲区
 * @param size 缓冲区大小
 * @param repo_id 仓库 ID
 * @return 0 成功，-1 失败
 */
int engine_temp_dir_create(char* buffer, size_t size, long long repo_id);

/**
 * 在指定根目录下生成唯一临时目录路径
 *
 * @param root 根目录，空指针或空串时使用系统临时目录
 * @param buffer 输出缓冲区
 * @param size 缓冲区大小
 * @param repo_id 仓库 ID
 * @return 0 成功，-1 失败
 */
int engine_temp_dir_create_in(const char* root, char* buffer, size_t size, long long repo_id);

/**
 * 递归删除目录树
 * <p>
 * 路径为空或目录不存在时视为无需删除并返回成功，只有实际删除失败才返回 -1。
 * </p>
 *
 * @param path 目录路径，空指针或空串视为无操作
 * @return 0 成功（或目录不存在），-1 存在无法删除的项
 */
int engine_temp_dir_remove(const char* path);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_COMMON_FS_ENGINE_TEMP_DIR_H */
