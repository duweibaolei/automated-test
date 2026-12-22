/**
 * @file impact_module.c
 * 影响分析模块的统一调度描述
 *
 * @Author ByDWL
 */

#include "impact_analyzer.h"

#include "runtime/engine_operations.h"

/**
 * 处理影响分析操作
 *
 * @param request EngineImpactRequest 指针
 * @param result ImpactResult 指针
 * @return 0 成功，-1 参数非法
 */
static int impact_module_handle(const void *request, void *result) {
  const EngineImpactRequest *impact_request = (const EngineImpactRequest *)request;
  ImpactResult *impact_result = (ImpactResult *)result;

  if (impact_request == NULL || impact_result == NULL) {
    return -1;
  }
  *impact_result = impact_analyzer_analyze_cancelable(
      impact_request->repo_id, impact_request->repo_url, impact_request->branch,
      impact_request->end_commit, impact_request->changed_files,
      impact_request->changed_file_count, impact_request->credential_type,
      impact_request->credential_key, impact_request->cancel_token);
  return 0;
}

/** 影响分析模块操作绑定 */
static const EngineOperationBinding g_impact_operations[] = {
    {ENGINE_OP_IMPACT_ANALYZE, impact_module_handle},
};

/** 影响分析模块描述 */
const EngineModule impact_analyzer_module = {
    "impact",
    NULL,
    NULL,
    g_impact_operations,
    sizeof(g_impact_operations) / sizeof(g_impact_operations[0]),
};
