/**
 * @file cancel_types.h
 * 请求取消契约
 * <p>
 * gRPC 层通过回调把取消状态传入 C 业务层，C 层在克隆后与逐文件循环中检查。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_CANCEL_TYPES_H
#define ATP_ENGINE_CANCEL_TYPES_H

#include <stddef.h>

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 取消检查回调
 *
 * @param user 调用方上下文
 * @return 非 0 表示请求已取消
 */
typedef int (*AtpCancelCheck)(void *user);

/**
 * 取消令牌
 */
typedef struct {
  AtpCancelCheck check; /**< 取消检查回调，可为 NULL */
  void *user;           /**< 回调上下文 */
} AtpCancelToken;

/**
 * 判断是否已请求取消
 *
 * @param token 取消令牌，可为 NULL
 * @return 1 已取消，0 未取消
 */
static inline int atp_cancel_requested(const AtpCancelToken *token) {
  if (token == NULL || token->check == NULL) {
    return 0;
  }
  return token->check(token->user) != 0 ? 1 : 0;
}

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_CANCEL_TYPES_H */
