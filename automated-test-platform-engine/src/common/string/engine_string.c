/**
 * @file engine_string.c
 * 引擎内部通用字符串工具实现
 *
 * @Author ByDWL
 */

#include "common/string/engine_string.h"

#include <stdlib.h>
#include <string.h>

char* atp_strdup(const char* value) {
  if (value == NULL) {
    return NULL;
  }
  return atp_strdup_limited(value, strlen(value));
}

char* atp_strdup_limited(const char* value, size_t max_length) {
  if (value == NULL) {
    return NULL;
  }

  size_t length = strlen(value);
  if (length > max_length) {
    length = max_length;
  }

  char* copy = (char*)malloc(length + 1U);
  if (copy == NULL) {
    return NULL;
  }
  memcpy(copy, value, length);
  copy[length] = '\0';
  return copy;
}

int atp_starts_with(const char* value, const char* prefix) {
  if (value == NULL || prefix == NULL) {
    return 0;
  }

  size_t prefix_length = strlen(prefix);
  if (prefix_length == 0U) {
    return 1;
  }
  return strncmp(value, prefix, prefix_length) == 0 ? 1 : 0;
}

/**
 * 判断字符是否结束 URL 权限段
 *
 * @param value 待判断字符
 * @return 结束返回 1
 */
static int atp_is_authority_terminator(char value) {
  return value == '/' || value == '?' || value == '#' || value == '\0';
}

const char* atp_mask_url_credentials(const char* text, char* buffer, size_t size) {
  size_t read_index = 0U;
  size_t write_index = 0U;

  if (buffer == NULL || size == 0U) {
    return buffer;
  }
  buffer[0] = '\0';
  if (text == NULL) {
    return buffer;
  }

  // 每轮至少预留 8 字节，保证 "://***@" 这类片段不会写越界
  while (text[read_index] != '\0' && write_index + 8U < size) {
    // 命中 scheme:// 后检查权限段是否携带 user:token@
    if (text[read_index] == ':' && text[read_index + 1U] == '/' &&
        text[read_index + 2U] == '/') {
      const size_t authority_start = read_index + 3U;
      size_t at_index = authority_start;

      while (!atp_is_authority_terminator(text[at_index]) && text[at_index] != '@') {
        at_index++;
      }
      buffer[write_index++] = ':';
      buffer[write_index++] = '/';
      buffer[write_index++] = '/';
      if (text[at_index] == '@' && at_index > authority_start) {
        buffer[write_index++] = '*';
        buffer[write_index++] = '*';
        buffer[write_index++] = '*';
        buffer[write_index++] = '@';
        read_index = at_index + 1U;
        continue;
      }
      read_index = authority_start;
      continue;
    }
    buffer[write_index++] = text[read_index++];
  }
  buffer[write_index] = '\0';
  return buffer;
}
