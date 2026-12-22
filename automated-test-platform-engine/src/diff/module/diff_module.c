/**
 * @file diff_module.c
 * 差异计算模块的统一调度描述
 *
 * @Author ByDWL
 */

#include "diff_engine.h"

#include "runtime/engine_operations.h"

/**
 * 处理差异计算操作
 *
 * @param request EngineDiffRequest 指针
 * @param result DiffResult 指针
 * @return 0 成功，-1 参数非法
 */
static int diff_module_handle(const void *request, void *result) {
  const EngineDiffRequest *diff_request = (const EngineDiffRequest *)request;
  DiffResult *diff_result = (DiffResult *)result;

  if (diff_request == NULL || diff_result == NULL) {
    return -1;
  }
  *diff_result = diff_engine_compute_cancelable(
      diff_request->repo_id, diff_request->repo_url, diff_request->branch,
      diff_request->start_commit, diff_request->end_commit,
      diff_request->credential_type, diff_request->credential_key,
      diff_request->cancel_token);
  return 0;
}

/** 差异模块操作绑定 */
static const EngineOperationBinding g_diff_operations[] = {
    {ENGINE_OP_DIFF_COMPUTE, diff_module_handle},
};

/** 差异计算模块描述 */
const EngineModule diff_engine_module = {
    "diff",
    NULL,
    NULL,
    g_diff_operations,
    sizeof(g_diff_operations) / sizeof(g_diff_operations[0]),
};
