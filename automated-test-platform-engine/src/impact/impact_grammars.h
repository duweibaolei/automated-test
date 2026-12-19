/**
 * @file impact_grammars.h
 * 影响分析使用的 tree-sitter 语法入口声明
 * <p>
 * 只声明 vendor 语法包导出的入口函数，不包含任何实现。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_GRAMMARS_H
#define ATP_ENGINE_IMPACT_GRAMMARS_H

#include "tree_sitter/api.h"

#ifdef __cplusplus
extern "C" {
#endif

/**
 * Java 语法
 *
 * @return 语法指针
 */
const TSLanguage* tree_sitter_java(void);

/**
 * TypeScript 语法
 *
 * @return 语法指针
 */
const TSLanguage* tree_sitter_typescript(void);

/**
 * TSX 语法（TypeScript + JSX）
 *
 * @return 语法指针
 */
const TSLanguage* tree_sitter_tsx(void);

/**
 * C 语法
 *
 * @return 语法指针
 */
const TSLanguage* tree_sitter_c(void);

/**
 * C++ 语法
 *
 * @return 语法指针
 */
const TSLanguage* tree_sitter_cpp(void);

/**
 * Python 语法
 *
 * @return 语法指针
 */
const TSLanguage* tree_sitter_python(void);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_GRAMMARS_H */
