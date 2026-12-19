# ============================================================
# tree-sitter 与语法包（vendor）
# ------------------------------------------------------------
# 版本
#   core      tree-sitter 0.22.6              (MIT)
#   java      tree-sitter-java v0.21.0        (MIT)
#   typescript tree-sitter-typescript v0.21.2 (MIT, 含 typescript/tsx)
#   c         tree-sitter-c v0.21.4           (MIT)
#   cpp       tree-sitter-cpp v0.22.2         (MIT)
#   python    tree-sitter-python v0.21.0      (MIT)
# 所有 grammar 的 LANGUAGE_VERSION 均为 14，与 core 的
# TREE_SITTER_LANGUAGE_VERSION 14 一致。
# ============================================================

# -------------------- 第三方告警抑制 --------------------
function(atp_silence_warnings target)
    if (MSVC)
        target_compile_options(${target} PRIVATE /W0)
    else ()
        target_compile_options(${target} PRIVATE -w)
    endif ()
endfunction()

# -------------------- 核心解析库 --------------------
# 上游只编译 src/lib.c（它按翻译单元包含其余 core .c），逐文件编译会重复定义
add_library(atp_tree_sitter STATIC
        src/lib.c
)
target_include_directories(atp_tree_sitter PUBLIC
        ${CMAKE_CURRENT_SOURCE_DIR}/include
)
set_target_properties(atp_tree_sitter PROPERTIES
        C_STANDARD 11
        C_STANDARD_REQUIRED ON
        POSITION_INDEPENDENT_CODE ON
)
atp_silence_warnings(atp_tree_sitter)

# -------------------- 语法包 --------------------
# 每个 grammar 独立静态库，各自带自己的 tree_sitter/parser.h，避免头文件互相覆盖
function(atp_add_grammar target directory)
    add_library(${target} STATIC ${ARGN})
    target_include_directories(${target} PRIVATE
            ${CMAKE_CURRENT_SOURCE_DIR}/grammars/${directory}
    )
    set_target_properties(${target} PROPERTIES
            C_STANDARD 11
            C_STANDARD_REQUIRED ON
            POSITION_INDEPENDENT_CODE ON
    )
    atp_silence_warnings(${target})
endfunction()

atp_add_grammar(atp_grammar_java java
        grammars/java/parser.c
)
atp_add_grammar(atp_grammar_typescript typescript
        grammars/typescript/parser.c
        grammars/typescript/scanner.c
)
atp_add_grammar(atp_grammar_tsx tsx
        grammars/tsx/parser.c
        grammars/tsx/scanner.c
)
atp_add_grammar(atp_grammar_c c
        grammars/c/parser.c
)
atp_add_grammar(atp_grammar_cpp cpp
        grammars/cpp/parser.c
        grammars/cpp/scanner.c
)
atp_add_grammar(atp_grammar_python python
        grammars/python/parser.c
        grammars/python/scanner.c
)
