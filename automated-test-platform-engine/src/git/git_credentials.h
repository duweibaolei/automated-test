/**
 * @file git_credentials.h
 * Git 共享凭证回调（内部头文件），负责转换 libgit2 凭证对象。
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_GIT_CREDENTIALS_H
#define ATP_ENGINE_GIT_CREDENTIALS_H

#if defined(ATP_HAVE_LIBGIT2)

#include <git2.h>

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 凭证参数
 */
typedef struct {
    const char* type;   /**< 凭证类型 */
    const char* key;    /**< 凭证内容 */
} DiffCredential;

/**
 * 凭证回调：按凭证类型提供 SSH 私钥或用户名密码
 *
 * @param out 输出凭证
 * @param url 远端地址
 * @param username_from_url URL 中的用户名
 * @param allowed_types 允许的凭证类型
 * @param payload 凭证参数
 * @return 0 成功，负数表示交给下一个回调
 */
int diff_credentials_cb(git_credential** out, const char* url,
                        const char* username_from_url, unsigned int allowed_types,
                        void* payload);

#ifdef __cplusplus
}
#endif

#endif /* ATP_HAVE_LIBGIT2 */

#endif /* ATP_ENGINE_GIT_CREDENTIALS_H */
