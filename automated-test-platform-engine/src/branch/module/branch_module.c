/**
 * @file branch_module.c
 * 分支枚举模块的统一调度描述
 *
 * @Author ByDWL
 */

#include "branch_lister.h"

#include "runtime/engine_operations.h"

/**
 * 处理分支枚举操作
 *
 * @param request EngineBranchRequest 指针
 * @param result BranchListResult 指针
 * @return 0 成功，-1 参数非法
 */
static int branch_module_handle(const void *request, void *result) {
  const EngineBranchRequest *branch_request = (const EngineBranchRequest *)request;
  BranchListResult *branch_result = (BranchListResult *)result;

  if (branch_request == NULL || branch_result == NULL) {
    return -1;
  }
  *branch_result = branch_lister_list(branch_request->repo_url,
                                      branch_request->credential_type,
                                      branch_request->credential_key);
  return 0;
}

/** 分支模块操作绑定 */
static const EngineOperationBinding g_branch_operations[] = {
    {ENGINE_OP_BRANCH_LIST, branch_module_handle},
};

/** 分支枚举模块描述 */
const EngineModule branch_lister_module = {
    "branch",
    NULL,
    NULL,
    g_branch_operations,
    sizeof(g_branch_operations) / sizeof(g_branch_operations[0]),
};
