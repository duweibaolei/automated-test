/**
 * @file impact_result.c
 * 影响分析结果组装实现
 * <p>
 * 只负责把已计算出的文件/符号转换为 ScopeImpact，并维护内存所有权；
 * 所有字段由本模块分配，调用方统一通过 impact_result_free 释放。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_result.h"
#include "impact_constants.h"

#include "common/cleanup/result_entry.h"
#include "common/engine_platform.h"
#include "common/string/engine_string.h"

#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "impact_internal.h"

/** 文件名缓冲区 */
static ATP_THREAD_LOCAL char g_impact_name_buffer[ATP_BUFFER_SIZE_SMALL];

/**
 * 判断路径是否包含片段
 *
 * @param path 路径
 * @param segment 片段
 * @return 包含返回 1
 */
static int contains_segment(const char *path, const char *segment) {

  if (path == NULL) {
    return 0;
  }

  const size_t segment_length = strlen(segment);
  if (segment_length == 0U) {
    return 0;
  }

  while (*path != '\0') {
    if (strncmp(path, segment, segment_length) == 0) {
      return 1;
    }
    ++path;
  }

  return 0;
}

/**
 * 判断路径是否以指定后缀结尾
 *
 * @param path 路径
 * @param suffix 后缀
 * @return 是返回 1
 */
static int ends_with(const char *path, const char *suffix) {
  const size_t path_length = strlen(path);
  const size_t suffix_length = strlen(suffix);
  if (suffix_length > path_length) {
    return 0;
  }

  return strcmp(path + path_length - suffix_length, suffix) == 0 ? 1 : 0;
}

/**
 * 初始化构建器
 *
 * @param builder 构建器
 */
void impact_result_builder_init(ImpactResultBuilder *builder) {
  if (builder == NULL) {
    return;
  }

  builder->impacts = NULL;
  builder->count = 0;
  builder->capacity = 0;
}

/**
 * 释放构建器持有的未移交内存
 *
 * @param builder 构建器
 */
void impact_result_builder_release(ImpactResultBuilder *builder) {

  if (builder == NULL) {
    return;
  }

  for (int index = 0; index < builder->count; ++index) {
    impact_scope_entry_release(&builder->impacts[index]);
  }
  free(builder->impacts);

  impact_result_builder_init(builder);
}

/**
 * 分配条目的基础字符串字段
 *
 * @param entry 条目
 * @param scope_type 范围类型
 * @param scope_name 范围名称
 * @param scope_path 范围路径
 * @param impact_kind 影响类型
 * @param evidence 影响依据
 * @return 0 成功，-1 内存不足
 */
static int impact_entry_alloc_fields(ScopeImpact *entry, const char *scope_type,
                                     const char *scope_name, const char *scope_path,
                                     const char *impact_kind, const char *evidence) {
  entry->scope_type = atp_strdup_limited(scope_type, IMPACT_SCOPE_TYPE_MAX);
  entry->scope_name = atp_strdup_limited(scope_name, IMPACT_SCOPE_NAME_MAX);
  entry->scope_path = atp_strdup_limited(scope_path, IMPACT_SCOPE_PATH_MAX);
  entry->impact_kind = impact_kind != NULL
                           ? atp_strdup_limited(impact_kind, IMPACT_IMPACT_KIND_MAX)
                           : NULL;
  entry->evidence = evidence != NULL
                        ? atp_strdup_limited(evidence, IMPACT_EVIDENCE_MAX)
                        : NULL;
  if (entry->scope_type == NULL || entry->scope_name == NULL ||
      entry->scope_path == NULL ||
      (impact_kind != NULL && entry->impact_kind == NULL) ||
      (evidence != NULL && entry->evidence == NULL)) {
    return -1;
  }
  return 0;
}

/**
 * 复制关联文件数组
 *
 * @param entry 条目
 * @param related_files 关联文件数组
 * @param related_count 数量
 * @return 0 成功，-1 内存不足
 */
static int impact_entry_alloc_related(ScopeImpact *entry,
                                      const char *const *related_files,
                                      int related_count) {
  int index;
  int limit;

  if (related_files == NULL || related_count <= 0) {
    return 0;
  }
  limit = related_count > IMPACT_MAX_RELATED_FILES ? IMPACT_MAX_RELATED_FILES
                                                   : related_count;
  entry->related_files = (char **)calloc((size_t)limit, sizeof(char *));
  if (entry->related_files == NULL) {
    return -1;
  }
  for (index = 0; index < limit; ++index) {
    entry->related_files[index] =
        atp_strdup_limited(related_files[index], IMPACT_SCOPE_PATH_MAX);
    if (entry->related_files[index] == NULL) {
      entry->related_file_count = index;
      return -1;
    }
  }
  entry->related_file_count = limit;
  return 0;
}

/**
 * 确认构建器数组容量足够
 *
 * @param builder 构建器
 * @return 0 成功，-1 内存不足
 */
static int impact_builder_reserve(ImpactResultBuilder *builder) {
  int next_capacity;
  ScopeImpact *grown;

  if (builder->count < builder->capacity) {
    return 0;
  }
  next_capacity = builder->capacity == 0 ? IMPACT_ARRAY_INITIAL_CAPACITY
                                         : builder->capacity * 2;
  grown = realloc(builder->impacts, (size_t)next_capacity * sizeof(ScopeImpact));
  if (grown == NULL) {
    return -1;
  }
  builder->impacts = grown;
  builder->capacity = next_capacity;
  return 0;
}

/**
 * 追加一条影响范围
 *
 * @param builder 构建器
 * @param scope_type 范围类型
 * @param scope_name 范围名称
 * @param scope_path 范围路径
 * @param impact_kind 影响类型（可为 NULL）
 * @param evidence 影响依据（可为 NULL）
 * @param related_files 关联文件数组
 * @param related_count 关联文件数量
 * @return 0 成功，-1 内存不足或达到上限
 */
int impact_result_builder_add(ImpactResultBuilder *builder,
                              const char *scope_type, const char *scope_name,
                              const char *scope_path, const char *impact_kind,
                              const char *evidence,
                              const char *const *related_files,
                              int related_count) {
  ScopeImpact entry;

  if (builder == NULL || scope_type == NULL || scope_name == NULL ||
      scope_path == NULL) {
    return -1;
  }
  if (builder->count >= IMPACT_MAX_IMPACTS) {
    return 0;
  }
  memset(&entry, 0, sizeof(entry));
  if (impact_entry_alloc_fields(&entry, scope_type, scope_name, scope_path,
                                impact_kind, evidence) != 0 ||
      impact_entry_alloc_related(&entry, related_files, related_count) != 0 ||
      impact_builder_reserve(builder) != 0) {
    impact_scope_entry_release(&entry);
    return -1;
  }
  builder->impacts[builder->count] = entry;
  ++builder->count;
  return 0;
}

/**
 * 把构建结果移交给 ImpactResult
 *
 * @param builder 构建器
 * @param result 输出结果
 */
void impact_result_builder_attach(ImpactResultBuilder *builder,
                                  ImpactResult *result) {
  if (builder == NULL || result == NULL) {
    return;
  }

  result->impacts = builder->impacts;
  result->impact_count = builder->count;

  builder->impacts = NULL;
  builder->count = 0;
  builder->capacity = 0;
}

/**
 * 按路径推导业务范围类型
 *
 * @param path 仓库相对路径
 * @return 范围类型编码（静态字符串）
 */
const char *impact_scope_type_for_path(const char *path) {
  if (path == NULL) {
    return IMPACT_SCOPE_BACKEND_SERVICE;
  }

  if (ends_with(path, IMPACT_PATH_PATTERN_SQL) || contains_segment(path, IMPACT_PATH_PATTERN_DATABASE) ||
      contains_segment(path, IMPACT_PATH_PATTERN_DB_MIGRATE)) {
    return IMPACT_SCOPE_DATABASE_TABLE;
  }
  if (ends_with(path, IMPACT_PATH_PATTERN_VUE)) {
    // 组件目录下的单文件组件归为组件，其余归为页面
    if (contains_segment(path, IMPACT_PATH_PATTERN_COMPONENTS) ||
        atp_starts_with(path, IMPACT_PATH_PATTERN_WEB_COMPONENTS)) {
      return IMPACT_SCOPE_FRONTEND_COMPONENT;
    }
    return IMPACT_SCOPE_FRONTEND_PAGE;
  }
  if (atp_starts_with(path, IMPACT_PATH_PATTERN_WEB) || contains_segment(path, IMPACT_PATH_PATTERN_WEB_INNER) ||
      atp_starts_with(path, IMPACT_PATH_PATTERN_FRONTEND) ||
      contains_segment(path, IMPACT_PATH_PATTERN_FRONTEND_INNER)) {
    if (contains_segment(path, IMPACT_PATH_PATTERN_COMPONENTS) ||
        atp_starts_with(path, IMPACT_PATH_PATTERN_WEB_COMPONENTS)) {
      return IMPACT_SCOPE_FRONTEND_COMPONENT;
    }
    if (contains_segment(path, IMPACT_PATH_PATTERN_VIEWS) ||
        contains_segment(path, IMPACT_PATH_PATTERN_PAGES)) {
      return IMPACT_SCOPE_FRONTEND_PAGE;
    }
    return IMPACT_SCOPE_FRONTEND_COMPONENT;
  }
  if (ends_with(path, IMPACT_PATH_PATTERN_CONTROLLER) || ends_with(path, IMPACT_PATH_PATTERN_RESOURCE) ||
      ends_with(path, IMPACT_PATH_PATTERN_ENDPOINT) ||
      contains_segment(path, IMPACT_PATH_PATTERN_API_INNER)) {
    return IMPACT_SCOPE_BACKEND_API;
  }

  return IMPACT_SCOPE_BACKEND_SERVICE;
}

/**
 * 取路径最后一段
 *
 * @param path 路径
 * @return 文件名
 */
const char *impact_scope_name_for_path(const char *path) {

  if (path == NULL) {
    return "";
  }

  const char *slash = strrchr(path, '/');
  (void)snprintf(g_impact_name_buffer, sizeof(g_impact_name_buffer), "%s",
                 slash == NULL ? path : slash + 1);

  return g_impact_name_buffer;
}
