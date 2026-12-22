/**
 * @file impact_path_index.h
 * 仓库文件路径索引
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_PATH_INDEX_H
#define ATP_ENGINE_IMPACT_PATH_INDEX_H

#include <stddef.h>

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 路径索引
 */
typedef struct {
    char** paths;       /**< 路径数组（已排序） */
    int count;          /**< 路径数量 */
    int capacity;       /**< 容量 */
} ImpactPathIndex;

/**
 * 初始化索引
 *
 * @param index 索引
 */
void impact_path_index_init(ImpactPathIndex* index);

/**
 * 释放索引
 *
 * @param index 索引
 */
void impact_path_index_release(ImpactPathIndex* index);

/**
 * 追加路径（不查重）
 *
 * @param index 索引
 * @param path 路径
 * @return 0 成功，-1 内存不足
 */
int impact_path_index_add(ImpactPathIndex* index, const char* path);

/**
 * 复制索引
 *
 * @param target 目标索引
 * @param source 源索引
 * @return 0 成功，-1 内存不足
 */
int impact_path_index_clone(ImpactPathIndex* target, const ImpactPathIndex* source);

/**
 * 排序索引
 *
 * @param index 索引
 */
void impact_path_index_sort(ImpactPathIndex* index);

/**
 * 查找路径（要求索引已排序）
 *
 * @param index 索引
 * @param path 路径
 * @return 下标，未找到返回 -1
 */
int impact_path_index_find(const ImpactPathIndex* index, const char* path);

/**
 * 读取路径
 *
 * @param index 索引
 * @param position 下标
 * @return 路径指针，越界返回 NULL
 */
const char* impact_path_index_get(const ImpactPathIndex* index, int position);

/**
 * 规范化变更文件路径输入
 * <p>
 * 统一分隔符、去掉前导 './' 与 '/'，使入参与仓库树路径可比。
 * </p>
 *
 * @param input 输入路径
 * @param out 输出缓冲区
 * @param capacity 容量
 */
void impact_path_index_normalize_input(const char* input, char* out, size_t capacity);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_PATH_INDEX_H */
