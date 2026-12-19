/**
 * @file test_engine_string.c
 * 通用字符串工具测试
 *
 * @Author ByDWL
 */

#include "common/string/engine_string.h"

#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#define ASSERT_TRUE(condition) do { \
    if (!(condition)) { \
      fprintf(stderr, "断言失败：%s（第 %d 行）\n", #condition, __LINE__); \
      return 1; \
    } \
  } while (0)

int main(void) {
  ASSERT_TRUE(atp_strdup(NULL) == NULL);
  ASSERT_TRUE(atp_starts_with(NULL, "a") == 0);
  ASSERT_TRUE(atp_starts_with("abc", NULL) == 0);
  ASSERT_TRUE(atp_starts_with("abc", "") == 1);
  ASSERT_TRUE(atp_starts_with("abc", "ab") == 1);
  ASSERT_TRUE(atp_starts_with("abc", "bc") == 0);

  char* full = atp_strdup("abcdef");
  ASSERT_TRUE(full != NULL && strcmp(full, "abcdef") == 0);
  free(full);

  char* limited = atp_strdup_limited("abcdef", 3U);
  ASSERT_TRUE(limited != NULL && strcmp(limited, "abc") == 0);
  free(limited);

  char* empty = atp_strdup_limited("abcdef", 0U);
  ASSERT_TRUE(empty != NULL && strcmp(empty, "") == 0);
  free(empty);

  char masked[128];

  ASSERT_TRUE(strcmp(atp_mask_url_credentials(
                         "https://user:token@host/repo.git", masked, sizeof(masked)),
                     "https://***@host/repo.git") == 0);
  ASSERT_TRUE(strcmp(atp_mask_url_credentials(
                         "https://host/repo.git", masked, sizeof(masked)),
                     "https://host/repo.git") == 0);
  ASSERT_TRUE(strcmp(atp_mask_url_credentials(
                         "https://host/author-service/repo.git", masked, sizeof(masked)),
                     "https://host/author-service/repo.git") == 0);
  ASSERT_TRUE(strcmp(atp_mask_url_credentials(
                         "clone https://a:b@h/r.git and https://c:d@h2/r2.git",
                         masked, sizeof(masked)),
                     "clone https://***@h/r.git and https://***@h2/r2.git") == 0);
  ASSERT_TRUE(strcmp(atp_mask_url_credentials("connection refused", masked, sizeof(masked)),
                     "connection refused") == 0);
  ASSERT_TRUE(strcmp(atp_mask_url_credentials(NULL, masked, sizeof(masked)), "") == 0);
  // 缓冲区不足时不得写越界，且结果以 0 结尾
  {
    char tiny[12];

    atp_mask_url_credentials("https://user:token@host/repo.git", tiny, sizeof(tiny));
    ASSERT_TRUE(strlen(tiny) < sizeof(tiny));
  }

  printf("test_engine_string：全部通过\n");
  return 0;
}
