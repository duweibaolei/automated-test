/**
 * @file impact_path_index.c
 * 仓库文件路径索引实现
 * <p>
 * 只维护仓库相对路径集合与二分查找，不感知语言或依赖关系。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_path_index.h"
#include "common/string/engine_string.h"
#include "impact_constants.h"
#include "impact_internal.h"

#include <stdlib.h>
#include <string.h>

/**
 * 路径比较函数
 *
 * @param left 左值
 * @param right 右值
 * @return 比较结果
 */
static int compare_paths(const void* left, const void* right) {
    const char* const* left_path = (const char* const*)left;
    const char* const* right_path = (const char* const*)right;

    return strcmp(*left_path, *right_path);
}

/**
 * 初始化索引
 *
 * @param index 索引
 */
void impact_path_index_init(ImpactPathIndex* index) {
    if (index == NULL) {
        return;
    }

    index->paths = NULL;
    index->count = 0;
    index->capacity = 0;
}

/**
 * 释放索引
 *
 * @param index 索引
 */
void impact_path_index_release(ImpactPathIndex* index) {
    if (index == NULL) {
        return;
    }

    for (int cursor = 0; cursor < index->count; ++cursor) {
        free(index->paths[cursor]);
    }
    free(index->paths);
    impact_path_index_init(index);
}

/**
 * 追加路径（不查重）
 *
 * @param index 索引
 * @param path 路径
 * @return 0 成功，-1 内存不足
 */
int impact_path_index_add(ImpactPathIndex* index, const char* path) {
    if (index == NULL || path == NULL || path[0] == '\0') {
        return 0;
    }

    char* copy = atp_strdup(path);
    if (copy == NULL) {
        return -1;
    }

    if (index->count == index->capacity) {
        const int next_capacity = (index->capacity == 0) ? IMPACT_PATH_INDEX_INITIAL_CAPACITY : index->capacity * 2;
        char** grown = (char**)realloc(index->paths, (size_t)next_capacity * sizeof(char*));

        if (grown == NULL) {
            free(copy);
            return -1;
        }
        index->paths = grown;
        index->capacity = next_capacity;
    }

    index->paths[index->count] = copy;
    ++index->count;

    return 0;
}

/**
 * 复制索引
 *
 * @param target 目标索引
 * @param source 源索引
 * @return 0 成功，-1 内存不足
 */
int impact_path_index_clone(ImpactPathIndex* target, const ImpactPathIndex* source) {
    if (target == NULL || source == NULL) {
        return 0;
    }

    impact_path_index_init(target);
    for (int cursor = 0; cursor < source->count; ++cursor) {
        if (impact_path_index_add(target, source->paths[cursor]) != 0) {
            impact_path_index_release(target);
            return -1;
        }
    }

    return 0;
}

/**
 * 排序索引
 *
 * @param index 索引
 */
void impact_path_index_sort(ImpactPathIndex* index) {
    if (index == NULL || index->count < 2) {
        return;
    }

    qsort(index->paths, (size_t)index->count, sizeof(char*), compare_paths);
}

/**
 * 查找路径（要求索引已排序）
 *
 * @param index 索引
 * @param path 路径
 * @return 下标，未找到返回 -1
 */
int impact_path_index_find(const ImpactPathIndex* index, const char* path) {
    int low = 0;

    if (index == NULL || path == NULL || index->count == 0) {
        return -1;
    }

    int high = index->count - 1;
    while (low <= high) {
        const int middle = low + (high - low) / 2;
        const int comparison = strcmp(index->paths[middle], path);

        if (comparison == 0) {
            return middle;
        }
        if (comparison < 0) {
            low = middle + 1;
        } else {
            high = middle - 1;
        }
    }

    return -1;
}

/**
 * 读取路径
 *
 * @param index 索引
 * @param position 下标
 * @return 路径指针，越界返回 NULL
 */
const char* impact_path_index_get(const ImpactPathIndex* index, int position) {
    if (index == NULL || position < 0 || position >= index->count) {
        return NULL;
    }

    return index->paths[position];
}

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
void impact_path_index_normalize_input(const char* input, char* out, size_t capacity) {
    size_t length = 0U;
    const char* cursor = input;

    if (capacity == 0U) {
        return;
    }
    out[0] = '\0';
    if (input == NULL) {
        return;
    }

    while (cursor[0] == '.' && cursor[1] == '/') {
        cursor += 2;
    }
    while (cursor[0] == '/') {
        ++cursor;
    }

    while (*cursor != '\0' && length + 1U < capacity) {
        out[length] = (*cursor == '\\') ? '/' : *cursor;
        ++length;
        ++cursor;
    }
    out[length] = '\0';
}
