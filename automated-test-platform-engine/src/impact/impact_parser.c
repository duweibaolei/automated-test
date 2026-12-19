/**
 * @file impact_parser.c
 * 影响分析源码解析入口实现
 * <p>
 * 本文件只负责解析结果的生命周期与容器管理，并把语言分派到对应的 tree-sitter
 * 提取器；语法规则全部由 tree-sitter 语法树 + query 承担。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_parser.h"
#include "impact_extract.h"

#include <stdlib.h>
#include <string.h>

/** 单文件依赖数量上限 */
#define IMPACT_MAX_DEPENDENCIES 200

/** 单文件符号数量上限 */
#define IMPACT_MAX_SYMBOLS 200

/**
 * 初始化解析结果
 *
 * @param file 解析结果
 */
void impact_parsed_file_init(ImpactParsedFile* file) {
    if (file == NULL) {
        return;
    }

    file->dependencies = NULL;
    file->dependency_count = 0;
    file->dependency_capacity = 0;
    file->symbols = NULL;
    file->symbol_count = 0;
    file->symbol_capacity = 0;
}

/**
 * 释放解析结果
 *
 * @param file 解析结果
 */
void impact_parsed_file_release(ImpactParsedFile* file) {
    int index;

    if (file == NULL) {
        return;
    }

    for (index = 0; index < file->dependency_count; ++index) {
        free(file->dependencies[index].specifier);
    }
    free(file->dependencies);

    for (index = 0; index < file->symbol_count; ++index) {
        free(file->symbols[index].name);
    }
    free(file->symbols);

    impact_parsed_file_init(file);
}

/**
 * 追加依赖项
 *
 * @param file 解析结果
 * @param specifier 说明符
 * @param length 说明符长度
 * @param kind 依赖种类
 * @param line 行号
 * @return 0 成功，-1 内存不足
 */
int impact_parsed_file_add_dependency(ImpactParsedFile* file, const char* specifier, size_t length,
                                      ImpactDependencyKind kind, int line) {
    if (file == NULL || specifier == NULL || length == 0U ||
        file->dependency_count >= IMPACT_MAX_DEPENDENCIES) {
        return 0;
    }

    char* copy = (char*)malloc(length + 1U);
    if (copy == NULL) {
        return -1;
    }
    memcpy(copy, specifier, length);
    copy[length] = '\0';

    for (int index = 0; index < file->dependency_count; ++index) {
        if (strcmp(file->dependencies[index].specifier, copy) == 0) {
            free(copy);
            return 0;
        }
    }

    if (file->dependency_count == file->dependency_capacity) {
        const int next_capacity = (file->dependency_capacity == 0) ? 16 : file->dependency_capacity * 2;
        ImpactDependency* grown = (ImpactDependency*)realloc(
            file->dependencies, (size_t)next_capacity * sizeof(ImpactDependency));

        if (grown == NULL) {
            free(copy);
            return -1;
        }
        file->dependencies = grown;
        file->dependency_capacity = next_capacity;
    }

    file->dependencies[file->dependency_count].specifier = copy;
    file->dependencies[file->dependency_count].kind = kind;
    file->dependencies[file->dependency_count].line = line;
    ++file->dependency_count;

    return 0;
}

/**
 * 追加符号
 *
 * @param file 解析结果
 * @param name 符号名
 * @param length 名称长度
 * @param kind 符号种类
 * @param line 行号
 * @return 0 成功，-1 内存不足
 */
int impact_parsed_file_add_symbol(ImpactParsedFile* file, const char* name, size_t length,
                                  ImpactSymbolKind kind, int line, int end_line) {
    if (file == NULL || name == NULL || length == 0U || file->symbol_count >= IMPACT_MAX_SYMBOLS) {
        return 0;
    }

    char* copy = (char*)malloc(length + 1U);
    if (copy == NULL) {
        return -1;
    }
    memcpy(copy, name, length);
    copy[length] = '\0';

    for (int index = 0; index < file->symbol_count; ++index) {
        if (file->symbols[index].kind == kind &&
            strcmp(file->symbols[index].name, copy) == 0) {
            free(copy);
            return 0;
        }
    }

    if (file->symbol_count == file->symbol_capacity) {
        const int next_capacity = (file->symbol_capacity == 0) ? 16 : file->symbol_capacity * 2;
        ImpactSymbol* grown = (ImpactSymbol*)realloc(
            file->symbols, (size_t)next_capacity * sizeof(ImpactSymbol));

        if (grown == NULL) {
            free(copy);
            return -1;
        }
        file->symbols = grown;
        file->symbol_capacity = next_capacity;
    }

    file->symbols[file->symbol_count].name = copy;
    file->symbols[file->symbol_count].kind = kind;
    file->symbols[file->symbol_count].line = line;
    file->symbols[file->symbol_count].end_line = end_line >= line ? end_line : line;
    ++file->symbol_count;

    return 0;
}

/**
 * 解析单个源码文件
 *
 * @param language 语言
 * @param source 源码
 * @param length 源码长度
 * @param out 输出解析结果
 * @return 0 成功，-1 内存不足
 */
int impact_parse_file(ImpactLanguage language, const char* source, size_t length,
                      ImpactParsedFile* out) {
    int rc;

    if (out == NULL) {
        return -1;
    }

    impact_parsed_file_init(out);
    if (language == IMPACT_LANGUAGE_UNKNOWN || source == NULL) {
        return 0;
    }

    switch (language) {
        case IMPACT_LANGUAGE_JAVA:
            rc = impact_extract_java(source, length, 0, out);
            break;
        case IMPACT_LANGUAGE_TYPESCRIPT:
        case IMPACT_LANGUAGE_JAVASCRIPT:
            rc = impact_extract_script(source, length, 0, out, NULL);
            break;
        case IMPACT_LANGUAGE_VUE:
            rc = impact_extract_vue(source, length, out);
            break;
        case IMPACT_LANGUAGE_C:
            rc = impact_extract_c(source, length, 0, 0, out);
            break;
        case IMPACT_LANGUAGE_CPP:
            rc = impact_extract_c(source, length, 0, 1, out);
            break;
        case IMPACT_LANGUAGE_PYTHON:
            rc = impact_extract_python(source, length, 0, out);
            break;
        default:
            rc = 0;
            break;
    }

    if (rc != 0) {
        impact_parsed_file_release(out);
    }

    return rc;
}
