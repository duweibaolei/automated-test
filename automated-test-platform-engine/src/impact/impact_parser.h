/**
 * @file impact_parser.h
 * 影响分析源码解析入口
 * <p>
 * 解析结果容器与 tree-sitter 驱动在这里；具体语言的语法规则在各
 * impact_extract_*.c 中。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_PARSER_H
#define ATP_ENGINE_IMPACT_PARSER_H

#include "impact_internal.h"

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 解析单个源码文件
 *
 * @param language 语言
 * @param source 源码
 * @param length 源码长度
 * @param out 输出解析结果（调用方负责释放）
 * @return 0 成功，-1 内存不足或查询失败
 */
int impact_parse_file(ImpactLanguage language, const char* source, size_t length,
                      ImpactParsedFile* out);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_PARSER_H */
