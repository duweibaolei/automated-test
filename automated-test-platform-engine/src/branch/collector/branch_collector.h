/**
 * @file branch_collector.h
 * 分支收集器内部接口
 * <p>
 * 仅维护分支列表的动态数组、默认标记与排序，不依赖 libgit2 与传输结果结构，
 * 便于分支枚举编排与远端读取各自独立测试。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_BRANCH_COLLECTOR_BRANCH_COLLECTOR_H
#define ATP_ENGINE_BRANCH_COLLECTOR_BRANCH_COLLECTOR_H

#include "types/branch_types.h"

#ifdef __cplusplus
extern "C" {
#endif

/** 分支收集器 */
typedef struct BranchCollector {
    BranchInfo* branches; /**< 分支数组 */
    int count;            /**< 已收集数量 */
    int capacity;         /**< 数组容量 */
} BranchCollector;

/**
 * 初始化收集器
 *
 * @param collector 收集器
 */
void branch_collector_init(BranchCollector* collector);

/**
 * 追加一个分支
 *
 * @param collector 收集器
 * @param name 分支名（不含 refs/heads/ 前缀）
 * @return 0 成功，-1 内存不足
 */
int branch_collector_add(BranchCollector* collector, const char* name);

/**
 * 按名称标记默认分支
 *
 * @param collector 收集器
 * @param default_name 默认分支名
 */
void branch_collector_mark_default(BranchCollector* collector, const char* default_name);

/**
 * 排序：默认分支置首，其余按名称升序
 *
 * @param collector 收集器
 */
void branch_collector_sort(BranchCollector* collector);

/**
 * 移交分支数组所有权给调用方
 *
 * @param collector 收集器
 * @param out_branches 输出数组指针
 * @param out_count 输出数量
 */
void branch_collector_take(BranchCollector* collector, BranchInfo** out_branches,
                           int* out_count);

/**
 * 释放收集器未移交的内存
 *
 * @param collector 收集器
 */
void branch_collector_release(BranchCollector* collector);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_BRANCH_COLLECTOR_BRANCH_COLLECTOR_H */
