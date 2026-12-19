/**
 * @file dependency_graph.h
 * 依赖图模块接口
 * <p>
 * 只保存「文件 → 依赖文件」的有向边，并提供反向依赖查询与反向闭包。
 * 不负责源码解析、路径解析或结果组装。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_DEPENDENCY_GRAPH_H
#define ATP_ENGINE_DEPENDENCY_GRAPH_H

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 依赖图（不透明句柄）
 */
typedef struct DependencyGraph DependencyGraph;

/**
 * 反向闭包命中项
 */
typedef struct {
  int file_index; /**< 受影响文件下标 */
  int depth;      /**< 距变更文件的层数，1 为直接依赖 */
} DependencyGraphHit;

/**
 * 创建依赖图
 *
 * @param file_count 文件数量
 * @param out 输出句柄
 * @return 0 成功，-1 内存不足
 */
int dependency_graph_create(int file_count, DependencyGraph **out);

/**
 * 释放依赖图
 *
 * @param graph 依赖图
 */
void dependency_graph_free(DependencyGraph *graph);

/**
 * 添加一条有向边
 *
 * @param graph 依赖图
 * @param from_file 依赖方文件下标
 * @param to_file 被依赖文件下标
 * @return 0 成功，-1 参数越界或内存不足
 */
int dependency_graph_add_edge(const DependencyGraph *graph, int from_file,
                              int to_file);

/**
 * 查询直接依赖方
 *
 * @param graph 依赖图
 * @param file_index 被依赖文件下标
 * @param out_count 输出数量
 * @return 依赖方下标数组（内部存储，不得释放），无结果时为 NULL
 */
const int *dependency_graph_direct_dependents(const DependencyGraph *graph,
                                              int file_index, int *out_count);

/**
 * 计算反向闭包
 * <p>
 * 从变更文件集合出发，沿反向依赖边遍历，返回深度 1..max_depth 的文件，
 * 结果按「深度升序、文件下标升序」排序，保证输出确定性。
 * </p>
 *
 * @param graph 依赖图
 * @param seeds 变更文件下标集合
 * @param seed_count 变更文件数量
 * @param max_depth 最大遍历深度
 * @param max_nodes 最大返回数量
 * @param out_hits 输出命中数组（调用方释放）
 * @param out_count 输出数量
 * @return 0 成功，-1 内存不足
 */
int dependency_graph_reverse_closure(const DependencyGraph *graph,
                                     const int *seeds, int seed_count,
                                     int max_depth, int max_nodes,
                                     DependencyGraphHit **out_hits,
                                     int *out_count);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_DEPENDENCY_GRAPH_H */
