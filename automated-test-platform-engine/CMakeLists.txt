# ============================================================
# AutomatedTestPlatform C 计算引擎 - CMake 配置
# ============================================================

cmake_minimum_required(VERSION 3.28)
project(automated-test-platform-engine
        VERSION 0.1.0
        DESCRIPTION "自动化测试平台 - C 计算引擎"
        LANGUAGES C CXX
)

# ==================== C/C++ 标准 ====================
set(CMAKE_C_STANDARD 17)
set(CMAKE_C_STANDARD_REQUIRED ON)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# ==================== 编译选项 ====================
if (MSVC)
    # 源码为 UTF-8，显式声明编码，避免中文注释/字符串在 GBK 代码页下被误解析
    add_compile_options(/W4 /utf-8)
else ()
    add_compile_options(-Wall -Wextra -Wpedantic)
endif ()

# ==================== 共享契约目录 ====================
# proto 唯一定义在 server 的 contracts 模块，C 引擎默认复用同一份文件
set(DELTA_PROTO_DIR
        "${CMAKE_CURRENT_SOURCE_DIR}/../automated-test-platform-server/automated-test-platform-contracts/proto"
        CACHE PATH "共享 proto 契约目录")
set(DELTA_PROTO_FILE "${DELTA_PROTO_DIR}/code_analysis.proto")

# ==================== gRPC 可选构建 ====================
option(ENABLE_GRPC "构建 gRPC 服务器（需要 conan install）" ON)
option(BUILD_TESTS "构建单元测试" ON)

set(GRPC_AVAILABLE FALSE)

if (ENABLE_GRPC)
    if (NOT EXISTS "${DELTA_PROTO_FILE}")
        message(WARNING
                "共享 proto 不存在：${DELTA_PROTO_FILE}\n"
                "请确认 automated-test-platform-server 目录完整，或通过 -DDELTA_PROTO_DIR 指定路径")
    else ()
        # 通过 Conan 生成的 CMakeDeps 发现依赖
        find_package(Protobuf CONFIG QUIET)
        find_package(gRPC CONFIG QUIET)

        if (Protobuf_FOUND AND gRPC_FOUND
                AND TARGET protobuf::protoc AND TARGET gRPC::grpc_cpp_plugin)
            set(GRPC_AVAILABLE TRUE)
            message(STATUS "找到 gRPC/Protobuf，构建完整服务器")
        else ()
            message(WARNING
                    "未找到 gRPC/Protobuf，降级为仅构建 C 业务逻辑\n"
                    "启用 gRPC Server 的前置条件：\n"
                    "  conan install . --build=missing -s build_type=Release\n"
                    "  cmake --preset conan-release\n"
                    "或使用 -DENABLE_GRPC=OFF 关闭该警告"
            )
        endif ()
    endif ()
else ()
    message(STATUS "gRPC Server 构建已禁用")
endif ()

# ==================== libgit2（可选） ====================
# 优先使用 conan install 提供的 CMakeDeps，其次回退到系统 pkg-config；
# 未安装时 diff 引擎返回明确错误码而非空结果
find_package(libgit2 CONFIG QUIET)
# Conan CMakeDeps 导出 libgit2::libgit2；发行版包导出 libgit2::libgit2package 且
# include 目录指向 include/git2，会遮蔽系统 stdint.h，因此该类包改用 pkg-config
if (libgit2_FOUND AND NOT TARGET libgit2::libgit2)
    set(libgit2_FOUND FALSE)
endif ()
if (NOT libgit2_FOUND)
    find_package(PkgConfig QUIET)
    if (PkgConfig_FOUND)
        pkg_check_modules(LIBGIT2_IMPORTED QUIET libgit2)
        if (LIBGIT2_IMPORTED_FOUND)
            add_library(libgit2::libgit2 UNKNOWN IMPORTED)
            set_target_properties(libgit2::libgit2 PROPERTIES
                    IMPORTED_LOCATION "${LIBGIT2_IMPORTED_LINK_LIBRARIES}"
                    INTERFACE_INCLUDE_DIRECTORIES "${LIBGIT2_IMPORTED_INCLUDE_DIRS}")
            set(libgit2_FOUND TRUE)
            message(STATUS "通过 pkg-config 找到 libgit2")
        endif ()
    endif ()
endif ()

# ==================== tree-sitter 解析器 ====================
# vendor 在 third_party/tree-sitter，纯 C，不引入 C++ 依赖
add_subdirectory(third_party/tree-sitter)
# core 以 src/lib.c 单编译单元包含其余源文件，unicode 头按 "unicode/..." 相对 src 引用
target_include_directories(atp_tree_sitter PRIVATE
        ${CMAKE_CURRENT_SOURCE_DIR}/third_party/tree-sitter/src
)

# ==================== C 业务逻辑库 ====================
# 始终构建，零 C++ 依赖
add_library(atp_engine_core STATIC
        src/branch/branch_lister.c
        src/branch/collector/branch_collector.c
        src/branch/remote/branch_remote.c
        src/branch/module/branch_module.c
        src/diff/diff_engine.c
        src/diff/collection/diff_callbacks.c
        src/diff/collection/diff_patch_budget.c
        src/diff/error/diff_error.c
        src/diff/engine/diff_session.c
        src/diff/engine/diff_collect_runner.c
        src/diff/module/diff_module.c
        src/git/git_credentials.c
        src/git/git_error.c
        src/git/cache/repo_cache.c
        src/git/cache/repo_cache_path.c
        src/graph/dependency_graph.c
        src/impact/impact_analysis_graph.c
        src/impact/analysis/impact_analyzer.c
        src/impact/analysis/impact_analysis_prepare.c
        src/impact/analysis/impact_analysis_execute.c
        src/impact/impact_changed_entries.c
        src/impact/entries/impact_changed_symbols.c
        src/impact/impact_impacted_entries.c
        src/impact/impact_error.c
        src/impact/impact_extract_c.c
        src/impact/impact_extract_java.c
        src/impact/impact_extract_python.c
        src/impact/impact_extract_script.c
        src/impact/impact_extract_util.c
        src/impact/impact_extract_vue.c
        src/impact/extract/impact_name_set.c
        src/impact/extract/vue/vue_text.c
        src/impact/extract/vue/vue_template.c
        src/impact/impact_language.c
        src/impact/impact_parser.c
        src/impact/impact_path_index.c
        src/impact/impact_repo.c
        src/impact/impact_repo_scan.c
        src/impact/impact_resolve_c.c
        src/impact/impact_resolve_java.c
        src/impact/impact_resolve_path.c
        src/impact/impact_resolve_python.c
        src/impact/impact_resolve_script.c
        src/impact/impact_resolve_vue.c
        src/impact/impact_resolver.c
        src/impact/impact_result.c
        src/impact/fallback/impact_analyzer_stub.c
        src/impact/fallback/impact_repo_stub.c
        src/impact/routes/parse/impact_route_lexer.c
        src/impact/routes/parse/impact_route_parser.c
        src/impact/routes/parse/impact_route_objects.c
        src/impact/routes/impact_route_map.c
        src/impact/routes/impact_route_resolve.c
        src/impact/module/impact_module.c
        src/bridge/bridge.c
        src/common/cleanup/result_free.c
        src/common/error/engine_error.c
        src/common/fs/engine_temp_dir.c
        src/common/string/engine_string.c
        src/health/health.c
        src/health/module/health_module.c
        src/runtime/engine_runtime.c
        src/runtime/engine_default_runtime.c
)
target_include_directories(atp_engine_core PUBLIC
        ${CMAKE_CURRENT_SOURCE_DIR}/include
)
# 模块内部头文件（如 git/git_credentials.h）供其他模块复用，避免复制凭证逻辑
target_include_directories(atp_engine_core PRIVATE
        ${CMAKE_CURRENT_SOURCE_DIR}/src
        ${CMAKE_CURRENT_SOURCE_DIR}/src/impact
)
target_compile_definitions(atp_engine_core PUBLIC
        ATP_ENGINE_VERSION="${PROJECT_VERSION}"
)
# 解析层唯一依赖 tree-sitter 与六个语法包
target_link_libraries(atp_engine_core PUBLIC
        atp_tree_sitter
        atp_grammar_java
        atp_grammar_typescript
        atp_grammar_tsx
        atp_grammar_c
        atp_grammar_cpp
        atp_grammar_python
)
set_target_properties(atp_engine_core PROPERTIES
        C_STANDARD 17
        C_STANDARD_REQUIRED ON
        POSITION_INDEPENDENT_CODE ON
)

# libgit2 接入：找到则启用真实 diff，否则编译期降级并在运行时返回错误码
if (libgit2_FOUND)
    target_link_libraries(atp_engine_core PUBLIC libgit2::libgit2)
    target_compile_definitions(atp_engine_core PUBLIC ATP_HAVE_LIBGIT2=1)
    message(STATUS "找到 libgit2，启用真实 diff 计算")
else ()
    message(STATUS "未找到 libgit2，diff 引擎将返回错误码")
endif ()

# ==================== 引擎配置库 ====================
# C++17，无 gRPC 依赖，ENABLE_GRPC=OFF 时也可构建和测试
add_library(atp_engine_config STATIC
        src/config/engine_config.cpp
)
target_include_directories(atp_engine_config PUBLIC
        ${CMAKE_CURRENT_SOURCE_DIR}/include
)
set_target_properties(atp_engine_config PROPERTIES
        CXX_STANDARD 17
        CXX_STANDARD_REQUIRED ON
        POSITION_INDEPENDENT_CODE ON
)

# ==================== gRPC Server ====================
if (GRPC_AVAILABLE)
    set(PROTO_GENERATED_DIR "${CMAKE_CURRENT_BINARY_DIR}/generated")
    file(MAKE_DIRECTORY ${PROTO_GENERATED_DIR})

    # Protobuf 消息代码
    add_custom_command(
            OUTPUT
            "${PROTO_GENERATED_DIR}/code_analysis.pb.cc"
            "${PROTO_GENERATED_DIR}/code_analysis.pb.h"
            COMMAND $<TARGET_FILE:protobuf::protoc>
            --proto_path=${DELTA_PROTO_DIR}
            --cpp_out=${PROTO_GENERATED_DIR}
            ${DELTA_PROTO_FILE}
            DEPENDS ${DELTA_PROTO_FILE}
            COMMENT "生成 Protobuf C++ 源码"
            VERBATIM
    )

    # gRPC Service 代码
    add_custom_command(
            OUTPUT
            "${PROTO_GENERATED_DIR}/code_analysis.grpc.pb.cc"
            "${PROTO_GENERATED_DIR}/code_analysis.grpc.pb.h"
            COMMAND $<TARGET_FILE:protobuf::protoc>
            --proto_path=${DELTA_PROTO_DIR}
            --grpc_out=${PROTO_GENERATED_DIR}
            --plugin=protoc-gen-grpc=$<TARGET_FILE:gRPC::grpc_cpp_plugin>
            ${DELTA_PROTO_FILE}
            DEPENDS
            ${DELTA_PROTO_FILE}
            "${PROTO_GENERATED_DIR}/code_analysis.pb.cc"
            COMMENT "生成 gRPC C++ 源码"
            VERBATIM
    )

    add_library(atp_engine_proto STATIC
            "${PROTO_GENERATED_DIR}/code_analysis.pb.cc"
            "${PROTO_GENERATED_DIR}/code_analysis.grpc.pb.cc"
    )
    target_include_directories(atp_engine_proto PUBLIC ${PROTO_GENERATED_DIR})
    target_link_libraries(atp_engine_proto PUBLIC
            protobuf::libprotobuf
            gRPC::grpc++
    )

    add_executable(automated-test-platform-engine
            src/main.cpp
            src/grpc/code_analysis_service.cpp
            src/grpc/mapping/proto_mapper.cpp
            src/grpc/server.cpp
    )
    target_include_directories(automated-test-platform-engine PRIVATE
            ${CMAKE_CURRENT_SOURCE_DIR}/include
            ${CMAKE_CURRENT_SOURCE_DIR}/src
            ${PROTO_GENERATED_DIR}
    )
    target_link_libraries(automated-test-platform-engine PRIVATE
            atp_engine_proto
            atp_engine_core
            atp_engine_config
            gRPC::grpc++
            protobuf::libprotobuf
    )
endif ()

# ==================== 测试 ====================
if (BUILD_TESTS)
    enable_testing()
    add_subdirectory(test)
endif ()
