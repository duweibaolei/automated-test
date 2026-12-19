/**
 * @file impact_internal.h
 * 影响分析内部共享类型
 * <p>
 * 只定义解析层、依赖图与结果组装之间传递的数据结构，不含任何实现逻辑。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_INTERNAL_H
#define ATP_ENGINE_IMPACT_INTERNAL_H

#include <stddef.h>

/** 路径缓冲区容量 */
#define IMPACT_PATH_CAPACITY 1024

/** 单条说明符最多解析目标数 */
#define IMPACT_MAX_RESOLVED_TARGETS 32

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 受影响语言
 */
typedef enum {
    IMPACT_LANGUAGE_UNKNOWN = 0,    /**< 不支持 */
    IMPACT_LANGUAGE_C,              /**< C */
    IMPACT_LANGUAGE_CPP,            /**< C++ */
    IMPACT_LANGUAGE_JAVA,           /**< Java */
    IMPACT_LANGUAGE_PYTHON,         /**< Python */
    IMPACT_LANGUAGE_TYPESCRIPT,     /**< TypeScript */
    IMPACT_LANGUAGE_JAVASCRIPT,     /**< JavaScript */
    IMPACT_LANGUAGE_VUE             /**< Vue 单文件组件 */
} ImpactLanguage;

/**
 * 依赖种类
 */
typedef enum {
    IMPACT_DEPENDENCY_INCLUDE = 0,  /**< C/C++ #include */
    IMPACT_DEPENDENCY_IMPORT,       /**< import 语句 */
    IMPACT_DEPENDENCY_REQUIRE,      /**< require 调用 */
    IMPACT_DEPENDENCY_EXPORT_FROM,  /**< export ... from 语句 */
    IMPACT_DEPENDENCY_COMPONENT     /**< Vue 模板组件引用 */
} ImpactDependencyKind;

/**
 * 依赖项
 */
typedef struct {
    char* specifier;                /**< 模块或头文件说明符 */
    ImpactDependencyKind kind;      /**< 依赖种类 */
    int line;                       /**< 所在行号 */
} ImpactDependency;

/**
 * 符号种类
 */
typedef enum {
    IMPACT_SYMBOL_TYPE = 0,         /**< 类型声明 */
    IMPACT_SYMBOL_FUNCTION,         /**< 函数定义或声明 */
    IMPACT_SYMBOL_METHOD            /**< 方法定义 */
} ImpactSymbolKind;

/**
 * 符号项
 */
typedef struct {
    char* name;                     /**< 符号名称 */
    ImpactSymbolKind kind;          /**< 符号种类 */
    int line;                       /**< 声明起始行号 */
    int end_line;                   /**< 符号体结束行号 */
} ImpactSymbol;

/**
 * 单文件解析结果
 */
typedef struct {
    ImpactDependency* dependencies; /**< 依赖数组 */
    int dependency_count;           /**< 依赖数量 */
    int dependency_capacity;        /**< 依赖容量 */
    ImpactSymbol* symbols;          /**< 符号数组 */
    int symbol_count;               /**< 符号数量 */
    int symbol_capacity;            /**< 符号容量 */
} ImpactParsedFile;

/**
 * 初始化解析结果
 *
 * @param file 解析结果
 */
void impact_parsed_file_init(ImpactParsedFile* file);

/**
 * 释放解析结果
 *
 * @param file 解析结果
 */
void impact_parsed_file_release(ImpactParsedFile* file);

/**
 * 追加依赖项（重复说明符会被忽略）
 *
 * @param file 解析结果
 * @param specifier 说明符
 * @param length 说明符长度
 * @param kind 依赖种类
 * @param line 行号
 * @return 0 成功，-1 内存不足
 */
int impact_parsed_file_add_dependency(ImpactParsedFile* file, const char* specifier, size_t length,
                                      ImpactDependencyKind kind, int line);

/**
 * 追加符号（同名同类型符号只保留一次）
 *
 * @param file 解析结果
 * @param name 符号名
 * @param length 名称长度
 * @param kind 符号种类
 * @param line 声明起始行号
 * @param end_line 符号体结束行号
 * @return 0 成功，-1 内存不足
 */
int impact_parsed_file_add_symbol(ImpactParsedFile* file, const char* name, size_t length,
                                  ImpactSymbolKind kind, int line, int end_line);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_INTERNAL_H */
