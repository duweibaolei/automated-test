/**
 * @file impact_route_lexer.c
 * 前端路由配置词法分析实现
 * <p>
 * 只做轻量的词法切分：标识符、字符串字面量与单字符标点，
 * 跳过空白与 JS/TS 注释，不做语法校验。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_routes_internal.h"

#include <ctype.h>
#include <stdlib.h>
#include <string.h>

/**
 * 初始化记号数组
 *
 * @param tokens 记号数组
 */
void impact_route_tokens_init(ImpactRouteTokens* tokens) {
    if (tokens == NULL) {
        return;
    }
    tokens->items = NULL;
    tokens->count = 0;
    tokens->capacity = 0;
}

/**
 * 释放记号数组
 *
 * @param tokens 记号数组
 */
void impact_route_tokens_release(ImpactRouteTokens* tokens) {
    int index;

    if (tokens == NULL) {
        return;
    }
    for (index = 0; index < tokens->count; ++index) {
        free(tokens->items[index].text);
    }
    free(tokens->items);
    impact_route_tokens_init(tokens);
}

/**
 * 追加记号
 *
 * @param tokens 记号数组
 * @param kind 记号种类
 * @param text 文本
 * @param length 文本长度
 * @return 0 成功，-1 内存不足
 */
static int tokens_add(ImpactRouteTokens* tokens, ImpactRouteTokenKind kind, const char* text,
                      size_t length) {
    char* copy;
    ImpactRouteToken* grown;

    // 超出上限后静默截断，避免异常大文件拖慢影响分析
    if (tokens->count >= IMPACT_MAX_ROUTE_TOKENS) {
        return 0;
    }
    if (length > IMPACT_SCOPE_PATH_MAX) {
        length = IMPACT_SCOPE_PATH_MAX;
    }
    copy = (char*)malloc(length + 1U);
    if (copy == NULL) {
        return -1;
    }
    memcpy(copy, text, length);
    copy[length] = '\0';

    if (tokens->count == tokens->capacity) {
        const int next = tokens->capacity == 0 ? IMPACT_ARRAY_INITIAL_CAPACITY : tokens->capacity * 2;

        grown = (ImpactRouteToken*)realloc(tokens->items,
                                           (size_t)next * sizeof(ImpactRouteToken));
        if (grown == NULL) {
            free(copy);
            return -1;
        }
        tokens->items = grown;
        tokens->capacity = next;
    }
    tokens->items[tokens->count].kind = kind;
    tokens->items[tokens->count].text = copy;
    ++tokens->count;
    return 0;
}

/**
 * 判断标识符起始字符
 *
 * @param value 字符
 * @return 是返回 1
 */
static int is_ident_start(unsigned char value) {
    return (value >= 'a' && value <= 'z') || (value >= 'A' && value <= 'Z') || value == '_' ||
           value == '$';
}

/**
 * 判断标识符后续字符
 *
 * @param value 字符
 * @return 是返回 1
 */
static int is_ident_char(unsigned char value) {
    return is_ident_start(value) || (value >= '0' && value <= '9');
}

/**
 * 跳过行注释与块注释
 *
 * @param content 文本
 * @param size 文本长度
 * @param cursor 当前下标
 */
static void skip_comment(const char* content, size_t size, size_t* cursor) {
    size_t position = *cursor + 2U;

    if (position <= size && content[*cursor + 1U] == '/') {
        while (position < size && content[position] != '\n') {
            ++position;
        }
    } else {
        while (position + 1U < size &&
               !(content[position] == '*' && content[position + 1U] == '/')) {
            ++position;
        }
        position = position + 1U < size ? position + 2U : size;
    }
    *cursor = position;
}

/**
 * 读取字符串字面量
 *
 * @param content 文本
 * @param size 文本长度
 * @param cursor 当前下标（位于引号）
 * @param tokens 记号数组
 * @return 0 成功，-1 内存不足
 */
static int read_string(const char* content, size_t size, size_t* cursor,
                       ImpactRouteTokens* tokens) {
    const char quote = content[*cursor];
    char buffer[IMPACT_SCOPE_PATH_MAX + 1U];
    size_t length = 0U;
    size_t position = *cursor + 1U;

    while (position < size && content[position] != quote) {
        char current = content[position];

        if (current == '\n' && quote != '`') {
            break;
        }
        if (current == '\\' && position + 1U < size) {
            ++position;
            current = content[position];
        }
        if (length < IMPACT_SCOPE_PATH_MAX) {
            buffer[length] = current;
            ++length;
        }
        ++position;
    }
    if (position < size && content[position] == quote) {
        ++position;
    }
    *cursor = position;
    buffer[length] = '\0';
    return tokens_add(tokens, IMPACT_ROUTE_TOKEN_STRING, buffer, length);
}

/**
 * 读取标识符
 *
 * @param content 文本
 * @param size 文本长度
 * @param cursor 当前下标
 * @param tokens 记号数组
 * @return 0 成功，-1 内存不足
 */
static int read_ident(const char* content, size_t size, size_t* cursor, ImpactRouteTokens* tokens) {
    const size_t start = *cursor;
    size_t position = start;

    while (position < size && is_ident_char((unsigned char)content[position])) {
        ++position;
    }
    *cursor = position;
    return tokens_add(tokens, IMPACT_ROUTE_TOKEN_IDENT, content + start, position - start);
}

/**
 * 把路由配置文本切分为记号
 *
 * @param content 文本内容
 * @param size 文本长度
 * @param out 输出记号数组
 * @return 0 成功，-1 内存不足
 */
int impact_route_lex(const char* content, size_t size, ImpactRouteTokens* out) {
    size_t cursor = 0U;
    int result = 0;

    if (out == NULL) {
        return 0;
    }
    impact_route_tokens_init(out);
    if (content == NULL) {
        return 0;
    }

    while (cursor < size && out->count < IMPACT_MAX_ROUTE_TOKENS) {
        const unsigned char current = (unsigned char)content[cursor];

        if (isspace(current)) {
            ++cursor;
        } else if (content[cursor] == '/' && cursor + 1U < size &&
                   (content[cursor + 1U] == '/' || content[cursor + 1U] == '*')) {
            skip_comment(content, size, &cursor);
        } else if (content[cursor] == '\'' || content[cursor] == '"' ||
                   content[cursor] == '`') {
            result = read_string(content, size, &cursor, out);
        } else if (is_ident_start(current)) {
            result = read_ident(content, size, &cursor, out);
        } else {
            char punct[1];
            punct[0] = content[cursor];
            result = tokens_add(out, IMPACT_ROUTE_TOKEN_PUNCT, punct, 1U);
            ++cursor;
        }
        if (result != 0) {
            impact_route_tokens_release(out);
            return -1;
        }
    }
    return 0;
}
