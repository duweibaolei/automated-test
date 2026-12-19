/**
 * @file impact_extract.h
 * 影响分析 tree-sitter 提取层内部接口
 * <p>
 * 解析职责全部由 tree-sitter 语法树 + query 承担：各语言提取器只负责把节点文本
 * 转换为 ImpactDependency / ImpactSymbol，路径解析与图算法仍在其他模块。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_EXTRACT_H
#define ATP_ENGINE_IMPACT_EXTRACT_H

#include <stddef.h>

#include "impact_internal.h"
#include "tree_sitter/api.h"

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 脚本导入名集合（Vue 模板 kebab-case 校验用）
 */
typedef struct {
    char** names;                   /**< 名称数组 */
    int count;                      /**< 名称数量 */
    int capacity;                   /**< 容量 */
} ImpactNameSet;

/**
 * 提取上下文
 */
typedef struct {
    ImpactParsedFile* file;         /**< 输出解析结果 */
    const char* source;             /**< 源码缓冲区 */
    size_t length;                  /**< 源码长度 */
    int line_offset;                /**< 行号偏移（Vue script 块） */
    ImpactNameSet* imports;         /**< 导入名集合，可为 NULL */
} ImpactExtractContext;

/**
 * 查询捕获回调
 *
 * @param context 提取上下文
 * @param name 捕获名
 * @param name_length 捕获名长度
 * @param node 捕获节点
 * @return 0 成功，-1 内存不足
 */
typedef int (*ImpactCaptureHandler)(ImpactExtractContext* context, const char* name,
                                    size_t name_length, TSNode node);

/**
 * 初始化名称集合
 *
 * @param set 名称集合
 */
void impact_name_set_init(ImpactNameSet* set);

/**
 * 释放名称集合
 *
 * @param set 名称集合
 */
void impact_name_set_release(ImpactNameSet* set);

/**
 * 追加名称（重复忽略）
 *
 * @param set 名称集合
 * @param value 名称
 * @param length 名称长度
 * @return 0 成功，-1 内存不足
 */
int impact_name_set_add(ImpactNameSet* set, const char* value, size_t length);

/**
 * 判断名称是否存在
 *
 * @param set 名称集合
 * @param value 名称
 * @return 存在返回 1
 */
int impact_name_set_contains(const ImpactNameSet* set, const char* value);

/**
 * 执行查询
 *
 * @param language 主语法
 * @param fallback 主语法解析出错时的后备语法（可为 NULL）
 * @param source 源码
 * @param length 源码长度
 * @param query_source 查询文本
 * @param handler 捕获回调
 * @param context 提取上下文
 * @return 0 成功，-1 内存不足或查询失败
 */
int impact_run_query(const TSLanguage* language, const TSLanguage* fallback,
                     const char* source, size_t length, const char* query_source,
                     ImpactCaptureHandler handler, ImpactExtractContext* context);

/**
 * 判断捕获名是否等于指定值
 *
 * @param name 捕获名
 * @param name_length 捕获名长度
 * @param expected 期望名称
 * @return 相同返回 1
 */
int impact_capture_is(const char* name, size_t name_length, const char* expected);

/**
 * 读取节点文本副本
 *
 * @param node 节点
 * @param source 源码
 * @param length 源码长度
 * @return 新字符串，失败返回 NULL
 */
char* impact_node_text(const TSNode* node, const char* source, size_t length);

/**
 * 节点起始行号（1 基，含偏移）
 *
 * @param node 节点
 * @param line_offset 行号偏移
 * @return 行号
 */
int impact_node_line(const TSNode* node, int line_offset);

/**
 * 节点结束行号（1 基，含偏移）
 *
 * @param node 节点
 * @param line_offset 行号偏移
 * @return 行号
 */
int impact_node_end_line(const TSNode* node, int line_offset);

/**
 * 去掉字符串字面量两端的定界符
 *
 * @param text 文本指针（输入输出）
 * @param length 文本长度（输入输出）
 */
void impact_unquote(const char** text, size_t* length);

/**
 * 追加节点文本依赖
 *
 * @param context 提取上下文
 * @param node 节点
 * @param kind 依赖种类
 * @param line 行号
 * @return 0 成功，-1 内存不足
 */
int impact_add_dependency_node(ImpactExtractContext* context, TSNode node,
                               ImpactDependencyKind kind, int line);

/**
 * 追加文本依赖
 *
 * @param context 提取上下文
 * @param text 文本
 * @param length 文本长度
 * @param kind 依赖种类
 * @param line 行号
 * @return 0 成功，-1 内存不足
 */
int impact_add_dependency_text(ImpactExtractContext* context, const char* text, size_t length,
                               ImpactDependencyKind kind, int line);

/**
 * 追加符号
 *
 * @param context 提取上下文
 * @param name 名称节点
 * @param kind 符号种类
 * @param line 声明起始行号
 * @param end_line 符号体结束行号
 * @return 0 成功，-1 内存不足
 */
int impact_add_symbol(ImpactExtractContext* context, TSNode name, ImpactSymbolKind kind, int line,
                      int end_line);

/**
 * Java 提取
 *
 * @param source 源码
 * @param length 源码长度
 * @param line_offset 行号偏移
 * @param out 输出解析结果
 * @return 0 成功，-1 失败
 */
int impact_extract_java(const char* source, size_t length, int line_offset, ImpactParsedFile* out);

/**
 * TS/JS 脚本提取
 *
 * @param source 源码
 * @param length 源码长度
 * @param line_offset 行号偏移
 * @param out 输出解析结果
 * @param imports 可选的导入名集合
 * @return 0 成功，-1 失败
 */
int impact_extract_script(const char* source, size_t length, int line_offset, ImpactParsedFile* out,
                          ImpactNameSet* imports);

/**
 * C/C++ 提取
 *
 * @param source 源码
 * @param length 源码长度
 * @param line_offset 行号偏移
 * @param is_cpp 是否 C++
 * @param out 输出解析结果
 * @return 0 成功，-1 失败
 */
int impact_extract_c(const char* source, size_t length, int line_offset, int is_cpp,
                     ImpactParsedFile* out);

/**
 * Python 提取
 *
 * @param source 源码
 * @param length 源码长度
 * @param line_offset 行号偏移
 * @param out 输出解析结果
 * @return 0 成功，-1 失败
 */
int impact_extract_python(const char* source, size_t length, int line_offset,
                          ImpactParsedFile* out);

/**
 * Vue 单文件组件提取
 *
 * @param source 源码
 * @param length 源码长度
 * @param out 输出解析结果
 * @return 0 成功，-1 失败
 */
int impact_extract_vue(const char* source, size_t length, ImpactParsedFile* out);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_EXTRACT_H */
