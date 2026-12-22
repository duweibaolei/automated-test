/**
 * @file branch_remote.h
 * 远端分支读取内部接口
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_BRANCH_REMOTE_BRANCH_REMOTE_H
#define ATP_ENGINE_BRANCH_REMOTE_BRANCH_REMOTE_H

#include "branch/collector/branch_collector.h"

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 通过 libgit2 匿名连接枚举远端分支并写入收集器
 *
 * @param repo_url 仓库 URL
 * @param credential_type 凭证类型
 * @param credential_key 凭证密钥
 * @param collector 分支收集器
 * @param out_code 失败时输出错误码，可为 NULL
 * @param out_message 失败时输出错误消息，可为 NULL
 * @return 0 成功，-1 失败
 */
int branch_remote_enumerate(const char* repo_url,
                            const char* credential_type,
                            const char* credential_key,
                            BranchCollector* collector,
                            int* out_code,
                            const char** out_message);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_BRANCH_REMOTE_BRANCH_REMOTE_H */
