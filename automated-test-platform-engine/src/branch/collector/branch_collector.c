/**
 * @file branch_collector.c
 * 分支收集器实现
 *
 * @Author ByDWL
 */

#include "branch/collector/branch_collector.h"

#include <stdlib.h>
#include <string.h>

#include "result_free.h"

/** 分支数组初始容量 */
#define BRANCH_INITIAL_CAPACITY 8

/**
 * 初始化收集器
 *
 * @param collector 收集器
 */
void branch_collector_init(BranchCollector* collector) {
    if (collector == NULL) {
        return;
    }
    collector->branches = NULL;
    collector->count = 0;
    collector->capacity = 0;
}

/**
 * 确认数组容量足够
 *
 * @param collector 收集器
 * @return 0 成功，-1 内存不足
 */
static int branch_collector_reserve(BranchCollector* collector) {
    int next_capacity;
    BranchInfo* grown;

    if (collector->count < collector->capacity) {
        return 0;
    }
    next_capacity = collector->capacity == 0 ? BRANCH_INITIAL_CAPACITY
                                             : collector->capacity * 2;
    grown = (BranchInfo*)realloc(collector->branches,
                                 sizeof(BranchInfo) * (size_t)next_capacity);
    if (grown == NULL) {
        return -1;
    }
    collector->branches = grown;
    collector->capacity = next_capacity;
    return 0;
}

/**
 * 追加一个分支
 *
 * @param collector 收集器
 * @param name 分支名
 * @return 0 成功，-1 内存不足
 */
int branch_collector_add(BranchCollector* collector, const char* name) {
    char* copy;
    size_t length;

    if (collector == NULL || name == NULL) {
        return -1;
    }
    if (branch_collector_reserve(collector) != 0) {
        return -1;
    }
    length = strlen(name) + 1U;
    copy = (char*)malloc(length);
    if (copy == NULL) {
        return -1;
    }
    memcpy(copy, name, length);
    collector->branches[collector->count].name = copy;
    collector->branches[collector->count].is_default = 0;
    collector->count += 1;
    return 0;
}

/**
 * 按名称标记默认分支
 *
 * @param collector 收集器
 * @param default_name 默认分支名
 */
void branch_collector_mark_default(BranchCollector* collector, const char* default_name) {
    int index;

    if (collector == NULL || default_name == NULL) {
        return;
    }
    for (index = 0; index < collector->count; ++index) {
        if (strcmp(collector->branches[index].name, default_name) == 0) {
            collector->branches[index].is_default = 1;
            return;
        }
    }
}

/**
 * 分支排序：默认分支置首，其余按名称升序
 *
 * @param left 左值
 * @param right 右值
 * @return 比较结果
 */
static int branch_compare(const void* left, const void* right) {
    const BranchInfo* left_branch = (const BranchInfo*)left;
    const BranchInfo* right_branch = (const BranchInfo*)right;

    if (left_branch->is_default != right_branch->is_default) {
        return left_branch->is_default != 0 ? -1 : 1;
    }
    return strcmp(left_branch->name, right_branch->name);
}

/**
 * 排序分支列表
 *
 * @param collector 收集器
 */
void branch_collector_sort(BranchCollector* collector) {
    if (collector == NULL || collector->count <= 1) {
        return;
    }
    qsort(collector->branches, (size_t)collector->count, sizeof(BranchInfo), branch_compare);
}

/**
 * 移交分支数组所有权给调用方
 *
 * @param collector 收集器
 * @param out_branches 输出数组指针
 * @param out_count 输出数量
 */
void branch_collector_take(BranchCollector* collector, BranchInfo** out_branches,
                           int* out_count) {
    if (out_branches != NULL) {
        *out_branches = collector == NULL ? NULL : collector->branches;
    }
    if (out_count != NULL) {
        *out_count = collector == NULL ? 0 : collector->count;
    }
    if (collector == NULL) {
        return;
    }
    collector->branches = NULL;
    collector->count = 0;
    collector->capacity = 0;
}

/**
 * 释放收集器未移交的内存
 *
 * @param collector 收集器
 */
void branch_collector_release(BranchCollector* collector) {
    BranchListResult partial;

    if (collector == NULL) {
        return;
    }
    // 复用公共释放实现，避免复制 BranchInfo 数组字段的释放逻辑
    memset(&partial, 0, sizeof(partial));
    branch_collector_take(collector, &partial.branches, &partial.branch_count);
    branch_list_result_free(&partial);
    collector->capacity = 0;
}
