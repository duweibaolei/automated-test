# ============================================================
# AutomatedTestPlatform C 引擎 - 测试配置
# ============================================================

# ==================== C 业务逻辑测试 ====================

add_executable(test_diff_engine
    diff/test_diff_engine.c
)
target_link_libraries(test_diff_engine PRIVATE atp_engine_core)
target_include_directories(test_diff_engine PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/../src
)
add_test(NAME test_diff_engine COMMAND test_diff_engine)
# 依赖远端环境变量的用例以 77 退出，ctest 记为跳过并保留原因
set_tests_properties(test_diff_engine PROPERTIES SKIP_RETURN_CODE 77)

# 公共临时目录模块不依赖 libgit2，单独编译以在无 libgit2 的预设下也能执行并发用例
find_package(Threads REQUIRED)
add_executable(test_engine_temp_dir
    common/test_engine_temp_dir.c
)
target_include_directories(test_engine_temp_dir PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/../src
)
target_link_libraries(test_engine_temp_dir PRIVATE atp_engine_core Threads::Threads)
add_test(NAME test_engine_temp_dir COMMAND test_engine_temp_dir)

add_executable(test_engine_runtime
    runtime/test_engine_runtime.c
)
target_link_libraries(test_engine_runtime PRIVATE atp_engine_core)
add_test(NAME test_engine_runtime COMMAND test_engine_runtime)

add_executable(test_branch_lister
    branch/test_branch_lister.c
)
target_link_libraries(test_branch_lister PRIVATE atp_engine_core)
add_test(NAME test_branch_lister COMMAND test_branch_lister)
set_tests_properties(test_branch_lister PROPERTIES SKIP_RETURN_CODE 77)

if (libgit2_FOUND)
    add_executable(test_impact_analyzer
        impact/test_impact_analyzer.c
    )
    target_link_libraries(test_impact_analyzer PRIVATE atp_engine_core)
    target_compile_definitions(test_impact_analyzer PRIVATE
        IMPACT_FIXTURE_DIR="${CMAKE_CURRENT_SOURCE_DIR}/impact/fixtures/golden-repo"
    )
    add_test(NAME test_impact_analyzer COMMAND test_impact_analyzer)

    add_executable(test_git_error
        git/test_git_error.c
    )
    target_link_libraries(test_git_error PRIVATE atp_engine_core)
    target_include_directories(test_git_error PRIVATE
        ${CMAKE_CURRENT_SOURCE_DIR}/../src
    )
    add_test(NAME test_git_error COMMAND test_git_error)

    add_executable(test_repo_cache
        git/test_repo_cache.c
    )
    target_link_libraries(test_repo_cache PRIVATE atp_engine_core)
    target_include_directories(test_repo_cache PRIVATE
        ${CMAKE_CURRENT_SOURCE_DIR}/../src
    )
    add_test(NAME test_repo_cache COMMAND test_repo_cache)
endif ()

# gRPC 服务实现用例：需要 protobuf 与 gRPC 生成代码
if (GRPC_AVAILABLE)
    add_executable(test_code_analysis_service
        grpc/test_code_analysis_service.cpp
        ${CMAKE_CURRENT_SOURCE_DIR}/../src/grpc/code_analysis_service.cpp
        ${CMAKE_CURRENT_SOURCE_DIR}/../src/grpc/mapping/proto_mapper.cpp
    )
    target_include_directories(test_code_analysis_service PRIVATE
        ${CMAKE_CURRENT_SOURCE_DIR}/../include
        ${CMAKE_CURRENT_SOURCE_DIR}/../src
        ${CMAKE_CURRENT_SOURCE_DIR}/../src/grpc
        ${PROTO_GENERATED_DIR}
    )
    target_link_libraries(test_code_analysis_service PRIVATE
        atp_engine_proto
        atp_engine_core
        gRPC::grpc++
        protobuf::libprotobuf
    )
    add_test(NAME test_code_analysis_service COMMAND test_code_analysis_service)
endif ()

add_executable(test_impact_parser
    impact/test_impact_parser.c
)
target_link_libraries(test_impact_parser PRIVATE atp_engine_core)
target_include_directories(test_impact_parser PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/../src
)
add_test(NAME test_impact_parser COMMAND test_impact_parser)

add_executable(test_result_free
    bridge/test_result_free.c
)
target_link_libraries(test_result_free PRIVATE atp_engine_core)
add_test(NAME test_result_free COMMAND test_result_free)

add_executable(test_engine_string
    common/test_engine_string.c
)
target_link_libraries(test_engine_string PRIVATE atp_engine_core)
target_include_directories(test_engine_string PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/../src
)
add_test(NAME test_engine_string COMMAND test_engine_string)

add_executable(test_engine_status
    common/test_engine_status.c
)
target_link_libraries(test_engine_status PRIVATE atp_engine_core)
target_include_directories(test_engine_status PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/../src
)
add_test(NAME test_engine_status COMMAND test_engine_status)

add_executable(test_health
    health/test_health.c
)
target_link_libraries(test_health PRIVATE atp_engine_core)
add_test(NAME test_health COMMAND test_health)

# ==================== 配置测试 ====================

add_executable(test_engine_config
    config/test_engine_config.cpp
)
target_link_libraries(test_engine_config PRIVATE atp_engine_config)
set_target_properties(test_engine_config PROPERTIES
    CXX_STANDARD 17
    CXX_STANDARD_REQUIRED ON
)
add_test(NAME test_engine_config COMMAND test_engine_config)

# ==================== gRPC 编译验证测试 ====================
if (GRPC_AVAILABLE)
    add_executable(test_grpc_server
        grpc/test_grpc_server.cpp
    )
    target_link_libraries(test_grpc_server PRIVATE
        atp_engine_proto
        atp_engine_core
        gRPC::grpc++
        protobuf::libprotobuf
    )
    target_include_directories(test_grpc_server PRIVATE
        ${PROTO_GENERATED_DIR}
    )
    add_test(NAME test_grpc_server COMMAND test_grpc_server)
endif ()
