/**
 * @file impact_name_set.c
 * 影响分析脚本导入名集合实现
 * <p>
 * 只负责去重追加、查询与释放名称集合，不包含语言解析规则。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_extract.h"
#include "impact_constants.h"

#include <stdlib.h>
#include <string.h>

/**
 * 初始化名称集合
 *
 * @param set 名称集合
 */
void impact_name_set_init(ImpactNameSet* set) {
    if (set == NULL) {
        return;
    }

    set->names = NULL;
    set->count = 0;
    set->capacity = 0;
}

/**
 * 释放名称集合
 *
 * @param set 名称集合
 */
void impact_name_set_release(ImpactNameSet* set) {
    if (set == NULL) {
        return;
    }

    for (int index = 0; index < set->count; ++index) {
        free(set->names[index]);
    }
    free(set->names);
    impact_name_set_init(set);
}

/**
 * 追加名称
 *
 * @param set 名称集合
 * @param value 名称
 * @param length 名称长度
 * @return 0 成功，-1 内存不足
 */
int impact_name_set_add(ImpactNameSet* set, const char* value, size_t length) {
    if (set == NULL || value == NULL || length == 0U || length > 512U) {
        return 0;
    }

    for (int index = 0; index < set->count; ++index) {
        if (strlen(set->names[index]) == length && memcmp(set->names[index], value, length) == 0) {
            return 0;
        }
    }

    char* copy = (char*)malloc(length + 1U);
    if (copy == NULL) {
        return -1;
    }
    memcpy(copy, value, length);
    copy[length] = '\0';

    if (set->count == set->capacity) {
        const int next_capacity =
            set->capacity == 0 ? IMPACT_ARRAY_INITIAL_CAPACITY : set->capacity * 2;
        char** grown = (char**)realloc(set->names, (size_t)next_capacity * sizeof(char*));

        if (grown == NULL) {
            free(copy);
            return -1;
        }
        set->names = grown;
        set->capacity = next_capacity;
    }

    set->names[set->count] = copy;
    ++set->count;

    return 0;
}

/**
 * 判断名称是否存在
 *
 * @param set 名称集合
 * @param value 名称
 * @return 存在返回 1
 */
int impact_name_set_contains(const ImpactNameSet* set, const char* value) {
    if (set == NULL || value == NULL) {
        return 0;
    }

    for (int index = 0; index < set->count; ++index) {
        if (strcmp(set->names[index], value) == 0) {
            return 1;
        }
    }

    return 0;
}
