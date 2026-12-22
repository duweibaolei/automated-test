/**
 * @file git_credentials.c
 * Git 共享凭证回调实现，只处理 libgit2 凭证提供策略。
 *
 * @Author ByDWL
 */

#include "git_credentials.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <string.h>
#include "common/engine_constants.h"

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
int git_credentials_cb(git_credential **out, const char *url,
                       const char *username_from_url,
                       unsigned int allowed_types, void *payload) {
  GitCredential *credential = (GitCredential *)payload;
  const char *username;
  char user_buffer[ATP_BUFFER_SIZE_FRAGMENT];
  const char *separator;

  (void)url;

  if (credential->key == NULL || credential->key[0] == '\0') {
    return GIT_PASSTHROUGH;
  }

  if ((allowed_types & GIT_CREDENTIAL_SSH_KEY) != 0U) {
    username = (username_from_url != NULL && username_from_url[0] != '\0')
                   ? username_from_url
                   : "git";
    // 私钥是内存内容而非路径，必须使用 *_memory_new; ssh_key_new 会把内容当作文件路径
    return git_credential_ssh_key_memory_new(out, username, NULL,
                                             credential->key, NULL);
  }

  if ((allowed_types & GIT_CREDENTIAL_USERPASS_PLAINTEXT) != 0U) {
    separator = strchr(credential->key, ':');
    if (separator != NULL) {
      size_t user_length = (size_t)(separator - credential->key);
      if (user_length >= sizeof(user_buffer)) {
        user_length = sizeof(user_buffer) - 1;
      }
      memcpy(user_buffer, credential->key, user_length);
      user_buffer[user_length] = '\0';
      return git_credential_userpass_plaintext_new(out, user_buffer,
                                                   separator + 1);
    }
    return git_credential_userpass_plaintext_new(out, "git", credential->key);
  }

  if ((allowed_types & GIT_CREDENTIAL_DEFAULT) != 0U) {
    return git_credential_default_new(out);
  }

  return GIT_PASSTHROUGH;
}

#else
/** 未启用 libgit2 时占位，避免空翻译单元告警 */
typedef int git_credentials_not_built;
#endif /* ATP_HAVE_LIBGIT2 */
