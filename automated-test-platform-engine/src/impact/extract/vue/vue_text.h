/**
 * @file vue_text.h
 * Vue 单文件组件文本扫描辅助接口
 * <p>
 * 只提供 Vue SFC 标签边界、字符分类与 kebab-case 名称转换等无状态辅助函数。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_EXTRACT_VUE_TEXT_H
#define ATP_ENGINE_IMPACT_EXTRACT_VUE_TEXT_H

#include <stddef.h>

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 判断是否空白字符
 *
 * @param value 字符
 * @return 是返回 1
 */
int vue_is_space(char value);

/**
 * 判断标签名合法字符
 *
 * @param value 字符
 * @return 合法返回 1
 */
int vue_is_tag_char(char value);

/**
 * 查找标签结束的 '>'
 *
 * @param source 源码
 * @param length 源码长度
 * @param start '<' 偏移
 * @return '>' 偏移，未找到返回 length
 */
size_t vue_find_tag_end(const char* source, size_t length, size_t start);

/**
 * 去除字符串两端空白
 *
 * @param raw 文本指针（输入输出）
 * @param length 文本长度（输入输出）
 */
void vue_trim_range(const char** raw, size_t* length);

/**
 * 跳过空白字符
 *
 * @param cursor 当前指针
 * @param end 结束指针
 * @return 新指针
 */
const char* vue_skip_spaces(const char* cursor, const char* end);

/**
 * kebab-case 转 PascalCase
 *
 * @param name 名称
 * @param length 名称长度
 * @param out 输出缓冲区
 * @param capacity 缓冲区容量
 * @return 名称长度
 */
int vue_kebab_to_pascal(const char* name, size_t length, char* out, size_t capacity);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_EXTRACT_VUE_TEXT_H */
