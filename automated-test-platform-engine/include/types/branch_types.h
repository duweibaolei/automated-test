/**
 * @file branch_types.h
 * 分支枚举公共结构体
 * <p>
 * 内存约定：branches 及其内部的 name 由引擎分配，
 * 调用方必须通过 branch_list_result_free 释放；
 * message 指向静态字符串或线程局部缓冲区，禁止释放。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_BRANCH_TYPES_H
#define ATP_ENGINE_BRANCH_TYPES_H

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 单个分支信息
 */
typedef struct {
    char* name;      /**< 分支名（不含 refs/heads/ 前缀） */
    int is_default;  /**< 是否为默认分支：1-是 0-否 */
} BranchInfo;

/**
 * 分支枚举结果
 */
typedef struct {
    int code;                /**< 业务码：200 成功 */
    const char* message;     /**< 可读消息（静态或线程局部） */
    BranchInfo* branches;    /**< 分支数组，可为 NULL */
    int branch_count;        /**< 分支数量 */
} BranchListResult;

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_BRANCH_TYPES_H */
