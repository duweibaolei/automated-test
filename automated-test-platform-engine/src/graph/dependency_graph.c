/**
 * @file dependency_graph.c
 * 依赖图模块实现
 * <p>
 * 采用反向邻接表：对每条 from -> to 的边，在 reverse[to] 中记录 from，
 * 从而直接支持「谁依赖了我」的查询。所有动态内存集中在本文件的释放函数中。
 * </p>
 *
 * @Author ByDWL
 */

#include "dependency_graph.h"

#include <stdlib.h>

/** 依赖图反向邻接表初始容量（每个节点的入边数预期较小） */
#define DEPENDENCY_GRAPH_LIST_INITIAL_CAPACITY 4

/**
 * 依赖图结构
 */
struct DependencyGraph {
  int file_count;          /**< 文件数量 */
  int **reverse_lists;     /**< 反向邻接表 */
  int *reverse_counts;     /**< 各表长度 */
  int *reverse_capacities; /**< 各表容量 */
};

/**
 * 命中项比较函数
 *
 * @param left 左值
 * @param right 右值
 * @return 比较结果
 */
static int compare_hits(const void *left, const void *right) {
  const DependencyGraphHit *left_hit = left;
  const DependencyGraphHit *right_hit = right;

  if (left_hit->depth != right_hit->depth) {
    return left_hit->depth - right_hit->depth;
  }

  return left_hit->file_index - right_hit->file_index;
}

/**
 * 创建依赖图
 *
 * @param file_count 文件数量
 * @param out 输出句柄
 * @return 0 成功，-1 内存不足
 */
int dependency_graph_create(const int file_count, DependencyGraph **out) {

  if (out == NULL || file_count < 0) {
    return -1;
  }

  DependencyGraph *graph = calloc(1U, sizeof(DependencyGraph));
  if (graph == NULL) {
    return -1;
  }
  graph->file_count = file_count;

  if (file_count > 0) {
    graph->reverse_lists = (int **)calloc((size_t)file_count, sizeof(int *));
    graph->reverse_counts = (int *)calloc((size_t)file_count, sizeof(int));
    graph->reverse_capacities = (int *)calloc((size_t)file_count, sizeof(int));

    if (graph->reverse_lists == NULL || graph->reverse_counts == NULL ||
        graph->reverse_capacities == NULL) {
      dependency_graph_free(graph);
      return -1;
    }
  }

  *out = graph;
  return 0;
}

/**
 * 释放依赖图
 *
 * @param graph 依赖图
 */
void dependency_graph_free(DependencyGraph *graph) {
  int cursor;

  if (graph == NULL) {
    return;
  }

  if (graph->reverse_lists != NULL) {
    for (cursor = 0; cursor < graph->file_count; ++cursor) {
      free(graph->reverse_lists[cursor]);
    }
  }
  free(graph->reverse_lists);
  free(graph->reverse_counts);
  free(graph->reverse_capacities);
  free(graph);
}

/**
 * 添加一条有向边
 *
 * @param graph 依赖图
 * @param from_file 依赖方文件下标
 * @param to_file 被依赖文件下标
 * @return 0 成功，-1 参数越界或内存不足
 */
int dependency_graph_add_edge(const DependencyGraph *graph, const int from_file,
                              const int to_file) {

  if (graph == NULL || from_file < 0 || from_file >= graph->file_count ||
      to_file < 0 || to_file >= graph->file_count) {
    return -1;
  }

  int *list = graph->reverse_lists[to_file];
  const int count = graph->reverse_counts[to_file];
  const int capacity = graph->reverse_capacities[to_file];

  if (count == capacity) {
    const int next_capacity =
        capacity == 0 ? DEPENDENCY_GRAPH_LIST_INITIAL_CAPACITY : capacity * 2;
    int *grown = realloc(list, (size_t)next_capacity * sizeof(int));

    if (grown == NULL) {
      return -1;
    }
    list = grown;
    graph->reverse_lists[to_file] = grown;
    graph->reverse_capacities[to_file] = next_capacity;
  }

  list[count] = from_file;
  graph->reverse_counts[to_file] = count + 1;

  return 0;
}

/**
 * 查询直接依赖方
 *
 * @param graph 依赖图
 * @param file_index 被依赖文件下标
 * @param out_count 输出数量
 * @return 依赖方下标数组（内部存储），无结果时为 NULL
 */
const int *dependency_graph_direct_dependents(const DependencyGraph *graph,
                                              const int file_index, int *out_count) {
  if (out_count != NULL) {
    *out_count = 0;
  }
  if (graph == NULL || file_index < 0 || file_index >= graph->file_count) {
    return NULL;
  }

  if (out_count != NULL) {
    *out_count = graph->reverse_counts[file_index];
  }

  return graph->reverse_counts[file_index] > 0
             ? graph->reverse_lists[file_index]
             : NULL;
}

/**
 * 初始化访问深度与种子队列
 *
 * @param graph 依赖图
 * @param seeds 种子下标
 * @param seed_count 种子数量
 * @param visited_depth 访问深度数组
 * @param queue_indices 队列下标数组
 * @param queue_depths 队列深度数组
 * @return 队尾位置
 */
static int dependency_graph_seed_queue(const DependencyGraph *graph,
                                       const int *seeds, const int seed_count,
                                       int *visited_depth, int *queue_indices,
                                       int *queue_depths) {
  int index;
  int tail = 0;

  for (index = 0; index < graph->file_count; ++index) {
    visited_depth[index] = -1;
  }
  for (index = 0; index < seed_count; ++index) {
    const int seed = seeds[index];

    if (seed < 0 || seed >= graph->file_count || visited_depth[seed] >= 0) {
      continue;
    }
    visited_depth[seed] = 0;
    queue_indices[tail] = seed;
    queue_depths[tail] = 0;
    ++tail;
  }
  return tail;
}

/**
 * 广度优先展开反向依赖闭包
 *
 * @param graph 依赖图
 * @param max_depth 最大深度
 * @param max_nodes 最大返回数量
 * @param visited_depth 访问深度数组
 * @param queue_indices 队列下标数组
 * @param queue_depths 队列深度数组
 * @param tail 队尾位置
 * @param hits 输出命中数组
 * @return 命中数量
 */
static int dependency_graph_expand_closure(const DependencyGraph *graph,
                                           int max_depth, int max_nodes,
                                           int *visited_depth, int *queue_indices,
                                           int *queue_depths, int tail,
                                           DependencyGraphHit *hits) {
  int head = 0;
  int hit_count = 0;
  const int capacity = graph->file_count;

  while (head < tail) {
    const int current = queue_indices[head];
    const int current_depth = queue_depths[head];
    int dependent_count = 0;
    const int *dependents;
    int cursor;

    ++head;
    if (current_depth >= max_depth) {
      continue;
    }
    dependents = dependency_graph_direct_dependents(graph, current, &dependent_count);
    for (cursor = 0; cursor < dependent_count; ++cursor) {
      const int dependent = dependents[cursor];
      const int next_depth = current_depth + 1;

      if (dependent < 0 || dependent >= graph->file_count ||
          visited_depth[dependent] >= 0) {
        continue;
      }
      visited_depth[dependent] = next_depth;
      if (hit_count < max_nodes) {
        hits[hit_count].file_index = dependent;
        hits[hit_count].depth = next_depth;
        ++hit_count;
      }
      if (tail < capacity) {
        queue_indices[tail] = dependent;
        queue_depths[tail] = next_depth;
        ++tail;
      }
    }
  }
  return hit_count;
}

/**
 * 计算反向闭包
 *
 * @param graph 依赖图
 * @param seeds 变更文件下标集合
 * @param seed_count 变更文件数量
 * @param max_depth 最大遍历深度
 * @param max_nodes 最大返回数量
 * @param out_hits 输出命中数组
 * @param out_count 输出数量
 * @return 0 成功，-1 内存不足
 */
int dependency_graph_reverse_closure(const DependencyGraph *graph,
                                     const int *seeds, const int seed_count,
                                     const int max_depth, const int max_nodes,
                                     DependencyGraphHit **out_hits,
                                     int *out_count) {
  int *visited_depth;
  int *queue_indices;
  int *queue_depths;
  DependencyGraphHit *hits;
  int tail;
  int hit_count;

  if (out_hits == NULL || out_count == NULL) {
    return -1;
  }
  *out_hits = NULL;
  *out_count = 0;
  if (graph == NULL || graph->file_count <= 0 || seeds == NULL ||
      seed_count <= 0 || max_depth <= 0 || max_nodes <= 0) {
    return 0;
  }
  visited_depth = (int *)malloc((size_t)graph->file_count * sizeof(int));
  queue_indices = (int *)malloc((size_t)graph->file_count * sizeof(int));
  queue_depths = (int *)malloc((size_t)graph->file_count * sizeof(int));
  hits = (DependencyGraphHit *)malloc((size_t)max_nodes * sizeof(DependencyGraphHit));
  if (visited_depth == NULL || queue_indices == NULL || queue_depths == NULL ||
      hits == NULL) {
    free(visited_depth);
    free(queue_indices);
    free(queue_depths);
    free(hits);
    return -1;
  }
  tail = dependency_graph_seed_queue(graph, seeds, seed_count, visited_depth,
                                     queue_indices, queue_depths);
  hit_count = dependency_graph_expand_closure(graph, max_depth, max_nodes,
                                              visited_depth, queue_indices,
                                              queue_depths, tail, hits);
  free(visited_depth);
  free(queue_indices);
  free(queue_depths);
  if (hit_count > 1) {
    qsort(hits, (size_t)hit_count, sizeof(DependencyGraphHit), compare_hits);
  }
  *out_hits = hits;
  *out_count = hit_count;
  return 0;
}
