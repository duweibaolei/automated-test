/**
 * @file test_impact_parser.c
 * 影响分析解析器定向测试
 * 使用源码片段验证 import/include/require 与符号提取，并证明注释与字符串中的
 * 伪代码不会被误判。测试不依赖 libgit2。
 *
 * @Author ByDWL
 */

#include <stdio.h>
#include <string.h>

#include "impact/impact_parser.h"

/** 断言宏 */
#define ASSERT_TRUE(condition, message)                                       \
    do {                                                                      \
        if (!(condition)) {                                                   \
            fprintf(stderr, "失败 %s:%d：%s\n", __FILE__, __LINE__, message); \
            return 1;                                                         \
        }                                                                     \
    } while (0)

/**
 * 判断依赖是否包含指定说明符
 *
 * @param parsed 解析结果
 * @param specifier 说明符
 * @return 包含返回 1
 */
static int dependency_contains(const ImpactParsedFile* parsed, const char* specifier) {
    int index;

    for (index = 0; index < parsed->dependency_count; ++index) {
        if (strcmp(parsed->dependencies[index].specifier, specifier) == 0) {
            return 1;
        }
    }

    return 0;
}

/**
 * 判断依赖是否以指定种类出现
 *
 * @param parsed 解析结果
 * @param specifier 说明符
 * @param kind 依赖种类
 * @return 包含返回 1
 */
static int dependency_kind_is(const ImpactParsedFile* parsed, const char* specifier,
                              ImpactDependencyKind kind) {
    int index;

    for (index = 0; index < parsed->dependency_count; ++index) {
        if (parsed->dependencies[index].kind == kind &&
            strcmp(parsed->dependencies[index].specifier, specifier) == 0) {
            return 1;
        }
    }

    return 0;
}

/**
 * 判断符号是否包含指定名称与种类
 *
 * @param parsed 解析结果
 * @param name 名称
 * @param kind 种类
 * @return 包含返回 1
 */
static int symbol_contains(const ImpactParsedFile* parsed, const char* name,
                           ImpactSymbolKind kind) {
    int index;

    for (index = 0; index < parsed->symbol_count; ++index) {
        if (parsed->symbols[index].kind == kind &&
            strcmp(parsed->symbols[index].name, name) == 0) {
            return 1;
        }
    }

    return 0;
}

/**
 * 判断符号结束行
 *
 * @param parsed 解析结果
 * @param name 名称
 * @param end_line 期望结束行
 * @return 匹配返回 1
 */
static int symbol_end_line_is(const ImpactParsedFile* parsed, const char* name, int end_line) {
    int index;

    for (index = 0; index < parsed->symbol_count; ++index) {
        if (strcmp(parsed->symbols[index].name, name) == 0 &&
            parsed->symbols[index].end_line == end_line) {
            return 1;
        }
    }

    return 0;
}

/**
 * 测试 Java 解析
 *
 * @return 0 成功
 */
static int test_java(void) {
    static const char SOURCE[] =
        "package demo;\n"
        "import static java.util.List.of;\n"
        "import com.demo.api.Controller;\n"
        "// import com.demo.comment.Ignored;\n"
        "/* import com.demo.block.Ignored; */\n"
        "public class Service {\n"
        "    private String text = \"import com.demo.string.Ignored;\";\n"
        "    public void run(int value) {\n"
        "        if (value > 0) { call(); }\n"
        "    }\n"
        "    private int call() { return 0; }\n"
        "}\n";
    ImpactParsedFile parsed;

    ASSERT_TRUE(impact_parse_file(IMPACT_LANGUAGE_JAVA, SOURCE, sizeof(SOURCE) - 1U, &parsed) == 0,
                "Java 解析失败");
    ASSERT_TRUE(parsed.dependency_count == 2, "Java 依赖数量错误");
    ASSERT_TRUE(dependency_contains(&parsed, "java.util.List.of"), "未识别 Java 静态导入");
    ASSERT_TRUE(dependency_contains(&parsed, "com.demo.api.Controller"), "未识别 Java 普通导入");
    ASSERT_TRUE(!dependency_contains(&parsed, "com.demo.comment.Ignored"), "Java 注释中的导入应被忽略");
    ASSERT_TRUE(!dependency_contains(&parsed, "com.demo.string.Ignored"), "Java 字符串中的导入应被忽略");
    ASSERT_TRUE(parsed.symbol_count == 3, "Java 符号数量错误");
    ASSERT_TRUE(symbol_contains(&parsed, "Service", IMPACT_SYMBOL_TYPE), "未识别 Java 类符号");
    ASSERT_TRUE(symbol_contains(&parsed, "run", IMPACT_SYMBOL_METHOD), "未识别 Java 方法符号 run");
    ASSERT_TRUE(symbol_contains(&parsed, "call", IMPACT_SYMBOL_METHOD), "未识别 Java 方法符号 call");
    ASSERT_TRUE(!symbol_contains(&parsed, "if", IMPACT_SYMBOL_METHOD), "Java 控制关键字不应作为方法符号");

    impact_parsed_file_release(&parsed);
    return 0;
}

/**
 * 测试 C 解析
 *
 * @return 0 成功
 */
static int test_c(void) {
    static const char SOURCE[] =
        "#include \"local.h\"\n"
        "#include <stdio.h>\n"
        "#define FAKE \"fake.h\"\n"
        "struct point { int x; int y; };\n"
        "static int helper(int value);\n"
        "int compute(struct point* p) {\n"
        "    if (p) { return helper(p->x); }\n"
        "    return 0;\n"
        "}\n"
        "const char* lookup(int value) { return 0; }\n";
    ImpactParsedFile parsed;

    ASSERT_TRUE(impact_parse_file(IMPACT_LANGUAGE_C, SOURCE, sizeof(SOURCE) - 1U, &parsed) == 0,
                "C 解析失败");
    ASSERT_TRUE(parsed.dependency_count == 2, "C 依赖数量错误");
    ASSERT_TRUE(dependency_contains(&parsed, "local.h"), "未识别 C 本地头文件包含");
    ASSERT_TRUE(dependency_contains(&parsed, "stdio.h"), "未识别 C 系统头文件包含");
    ASSERT_TRUE(!dependency_contains(&parsed, "fake.h"), "C 宏中的伪包含应被忽略");
    ASSERT_TRUE(parsed.symbol_count == 4, "C 符号数量错误");
    ASSERT_TRUE(symbol_contains(&parsed, "point", IMPACT_SYMBOL_TYPE), "未识别 C 结构体符号");
    ASSERT_TRUE(symbol_contains(&parsed, "helper", IMPACT_SYMBOL_FUNCTION), "未识别 C 函数原型符号");
    ASSERT_TRUE(symbol_contains(&parsed, "compute", IMPACT_SYMBOL_FUNCTION), "未识别 C 函数符号");
    ASSERT_TRUE(symbol_contains(&parsed, "lookup", IMPACT_SYMBOL_FUNCTION), "未识别指针返回类型的 C 函数");
    ASSERT_TRUE(!symbol_contains(&parsed, "if", IMPACT_SYMBOL_FUNCTION), "C 控制关键字不应作为函数符号");

    impact_parsed_file_release(&parsed);
    return 0;
}

/**
 * 测试 Python 解析
 *
 * @return 0 成功
 */
static int test_python(void) {
    static const char SOURCE[] =
        "import os.path\n"
        "from .models import Order\n"
        "# import ignored.module\n"
        "def build(order):\n"
        "    \"\"\"import triple.ignored\"\"\"\n"
        "    return Order(order)\n"
        "class Builder:\n"
        "    def __init__(self):\n"
        "        pass\n";
    ImpactParsedFile parsed;

    ASSERT_TRUE(impact_parse_file(IMPACT_LANGUAGE_PYTHON, SOURCE, sizeof(SOURCE) - 1U, &parsed) ==
                    0,
                "Python 解析失败");
    ASSERT_TRUE(parsed.dependency_count == 3, "Python 依赖数量错误");
    ASSERT_TRUE(dependency_contains(&parsed, "os.path"), "未识别 Python 导入");
    ASSERT_TRUE(dependency_contains(&parsed, ".models"), "未识别 Python 相对导入");
    ASSERT_TRUE(dependency_contains(&parsed, ".models.Order"), "未识别 Python from 导入成员");
    ASSERT_TRUE(!dependency_contains(&parsed, "ignored.module"), "Python 注释中的导入应被忽略");
    ASSERT_TRUE(!dependency_contains(&parsed, "triple.ignored"), "Python 字符串中的导入应被忽略");
    ASSERT_TRUE(parsed.symbol_count == 3, "Python 符号数量错误");
    ASSERT_TRUE(symbol_contains(&parsed, "build", IMPACT_SYMBOL_FUNCTION), "未识别 Python 函数");
    ASSERT_TRUE(symbol_contains(&parsed, "Builder", IMPACT_SYMBOL_TYPE), "未识别 Python 类");
    ASSERT_TRUE(symbol_contains(&parsed, "__init__", IMPACT_SYMBOL_FUNCTION), "未识别 Python 初始化方法");
    ASSERT_TRUE(symbol_end_line_is(&parsed, "build", 6), "Python 函数体结束行错误");
    ASSERT_TRUE(symbol_end_line_is(&parsed, "Builder", 9), "Python 类体结束行错误");

    impact_parsed_file_release(&parsed);
    return 0;
}

/**
 * 测试 TypeScript 解析
 *
 * @return 0 成功
 */
static int test_typescript(void) {
    static const char SOURCE[] =
        "import { A } from './a';\n"
        "import type { B } from \"../b\";\n"
        "const y = require('./c');\n"
        "const x = (value: number) => value;\n"
        "// import { C } from './comment';\n"
        "const text = \"import { D } from './string'\";\n"
        "export function run(a: A): B { return a as any; }\n"
        "export class Runner {}\n"
        "interface Shape {}\n"
        "export const Widget = () => <div>{1}</div>;\n";
    ImpactParsedFile parsed;

    ASSERT_TRUE(impact_parse_file(IMPACT_LANGUAGE_TYPESCRIPT, SOURCE, sizeof(SOURCE) - 1U,
                                  &parsed) == 0,
                "TypeScript 解析失败");
    ASSERT_TRUE(parsed.dependency_count == 3, "TypeScript 依赖数量错误");
    ASSERT_TRUE(dependency_contains(&parsed, "./a"), "未识别 TypeScript 导入");
    ASSERT_TRUE(dependency_contains(&parsed, "../b"), "未识别 TypeScript 类型导入");
    ASSERT_TRUE(dependency_contains(&parsed, "./c"), "未识别 TypeScript require 导入");
    ASSERT_TRUE(!dependency_contains(&parsed, "./comment"), "TypeScript 注释中的导入应被忽略");
    ASSERT_TRUE(!dependency_contains(&parsed, "./string"), "TypeScript 字符串中的导入应被忽略");
    ASSERT_TRUE(parsed.symbol_count == 5, "TypeScript 符号数量错误");
    ASSERT_TRUE(symbol_contains(&parsed, "run", IMPACT_SYMBOL_FUNCTION), "未识别 TypeScript 函数");
    ASSERT_TRUE(symbol_contains(&parsed, "Runner", IMPACT_SYMBOL_TYPE), "未识别 TypeScript 类");
    ASSERT_TRUE(symbol_contains(&parsed, "Shape", IMPACT_SYMBOL_TYPE), "未识别 TypeScript 接口");
    ASSERT_TRUE(symbol_contains(&parsed, "x", IMPACT_SYMBOL_FUNCTION), "未识别 TypeScript 箭头函数");
    ASSERT_TRUE(symbol_contains(&parsed, "Widget", IMPACT_SYMBOL_FUNCTION), "未识别 TSX 回退箭头函数");

    impact_parsed_file_release(&parsed);
    return 0;
}

/**
 * 测试 Vue 单文件组件解析
 *
 * @return 0 成功
 */
static int test_vue(void) {
    static const char SOURCE[] =
        "<!-- <IgnoredWidget /> -->\n"
        "<template>\n"
        "  <div class=\"user-table\">\n"
        "    <el-row></el-row>\n"
        "    <user-row :user=\"row\" />\n"
        "    <unused-widget />\n"
        "    <UserTable :rows=\"rows\" />\n"
        "    <UserRow\n"
        "      v-for=\"row in rows\"\n"
        "      :user=\"row\"\n"
        "    />\n"
        "    <component :is=\"'./DynamicWidget.vue'\" />\n"
        "    <component :is=\"'KebabWidget'\" />\n"
        "    <component :is=\"dynamicName\" />\n"
        "  </div>\n"
        "</template>\n"
        "<script setup lang=\"ts\">\n"
        "import type { User } from '@/api/user';\n"
        "import UserRow from './UserRow.vue';\n"
        "import KebabWidget from './KebabWidget.vue';\n"
        "export { default as LegacyRow } from './LegacyRow.vue';\n"
        "const text = \"import { X } from './string'\";\n"
        "const fake = \"<template><FakeWidget /></template>\";\n"
        "</script>\n";
    ImpactParsedFile parsed;

    ASSERT_TRUE(impact_parse_file(IMPACT_LANGUAGE_VUE, SOURCE, sizeof(SOURCE) - 1U, &parsed) == 0,
                "Vue 解析失败");
    ASSERT_TRUE(dependency_contains(&parsed, "@/api/user"), "未识别 Vue 别名类型导入");
    ASSERT_TRUE(dependency_contains(&parsed, "./UserRow.vue"), "未识别 Vue 相对组件导入");
    ASSERT_TRUE(dependency_contains(&parsed, "./LegacyRow.vue"), "未识别 Vue export from 依赖");
    ASSERT_TRUE(dependency_kind_is(&parsed, "./LegacyRow.vue", IMPACT_DEPENDENCY_EXPORT_FROM),
                "Vue export from 依赖种类错误");
    ASSERT_TRUE(dependency_kind_is(&parsed, "UserTable", IMPACT_DEPENDENCY_COMPONENT),
                "未识别 Vue 模板组件");
    ASSERT_TRUE(dependency_kind_is(&parsed, "UserRow", IMPACT_DEPENDENCY_COMPONENT),
                "未识别 Vue 多行组件标签");
    ASSERT_TRUE(!dependency_contains(&parsed, "IgnoredWidget"), "Vue HTML 注释中的组件应被忽略");
    ASSERT_TRUE(!dependency_contains(&parsed, "el-row"), "未导入的 kebab-case HTML 标签应被忽略");
    ASSERT_TRUE(dependency_kind_is(&parsed, "UserRow", IMPACT_DEPENDENCY_COMPONENT),
                "未识别已导入的 kebab-case Vue 组件");
    ASSERT_TRUE(!dependency_contains(&parsed, "UnusedWidget"), "未导入的 kebab-case 组件应被忽略");
    ASSERT_TRUE(dependency_kind_is(&parsed, "KebabWidget", IMPACT_DEPENDENCY_COMPONENT),
                "未识别 Vue 动态组件名称");
    ASSERT_TRUE(dependency_kind_is(&parsed, "./DynamicWidget.vue", IMPACT_DEPENDENCY_IMPORT),
                "未识别 Vue 动态组件路径");
    ASSERT_TRUE(!dependency_contains(&parsed, "dynamicName"), "Vue 动态表达式应被忽略");
    ASSERT_TRUE(!dependency_contains(&parsed, "FakeWidget"), "Vue 脚本中的模板字符串应被忽略");
    ASSERT_TRUE(!dependency_contains(&parsed, "./string"), "Vue 脚本字符串中的导入应被忽略");

    impact_parsed_file_release(&parsed);
    return 0;
}

/**
 * 测试入口
 *
 * @return 0 成功
 */
int main(void) {
    if (test_java() != 0) {
        return 1;
    }
    if (test_c() != 0) {
        return 1;
    }
    if (test_python() != 0) {
        return 1;
    }
    if (test_typescript() != 0) {
        return 1;
    }
    if (test_vue() != 0) {
        return 1;
    }

    printf("test_impact_parser：全部通过\n");
    return 0;
}
