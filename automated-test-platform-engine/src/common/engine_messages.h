/**
 * @file engine_messages.h
 * 引擎跨模块共享提示文案常量。
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_MESSAGES_H
#define ATP_ENGINE_MESSAGES_H

#ifdef __cplusplus
extern "C" {
#endif

/** 仓库 URL 必填提示 */
#define ATP_ENGINE_MSG_REPO_URL_REQUIRED "仓库 URL 不能为空"
/** 仓库凭证无效或权限不足提示模板 */
#define ATP_ENGINE_MSG_REPO_AUTH_FAILED_FORMAT "仓库凭证无效或权限不足：%s"
/** 仓库不可达提示模板 */
#define ATP_ENGINE_MSG_REPO_UNREACHABLE_FORMAT "仓库不可达：%s"
/** 未编译 libgit2 支持提示 */
#define ATP_ENGINE_MSG_LIBGIT2_NOT_COMPILED "未编译 libgit2 支持"
/** 请求已取消提示 */
#define ATP_ENGINE_MSG_REQUEST_CANCELLED "请求已取消"
/** 引擎处理超时中断提示 */
#define ATP_ENGINE_MSG_TIMEOUT_INTERRUPTED "引擎处理超时，已中断"

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_MESSAGES_H */
