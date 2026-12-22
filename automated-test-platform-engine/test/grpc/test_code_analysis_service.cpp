/**
 * @file test_code_analysis_service.cpp
 * gRPC 服务实现用例
 * <p>
 * 真实实例化 CodeAnalysisServiceImpl 并调用 HealthCheck 与参数错误的
 * ComputeDiff，验证服务对象可构造、字段映射、traceId 回显与 499 取消分支。
 * </p>
 *
 * @Author ByDWL
 */

#include "code_analysis_service.h"
#include "grpc/guard/rpc_cancel.h"
#include "grpc/guard/rpc_interruption.h"
#include "grpc/guard/rpc_observability.h"

#include <grpcpp/grpcpp.h>

#include <chrono>
#include <cstdio>
#include <cstdlib>
#include <iostream>
#include <sstream>
#include <string>
#include <thread>

#define ASSERT_EQ(a, b) do { \
    if ((a) != (b)) { \
        std::fprintf(stderr, "断言失败：%s == %s（第 %d 行）\n", #a, #b, __LINE__); \
        return 1; \
    } \
} while (0)

/**
 * 判断文本是否包含指定片段
 *
 * @param text 待检查文本
 * @param fragment 目标片段
 * @return 包含返回 true
 */
bool contains(const std::string& text, const std::string& fragment) {
    return text.find(fragment) != std::string::npos;
}

/**
 * 设置环境变量
 *
 * @param name 变量名
 * @param value 变量值
 */
void set_env(const char* name, const char* value) {
#ifdef _WIN32
    _putenv_s(name, value);
#else
    setenv(name, value, 1);
#endif
}

/**
 * 清除环境变量
 *
 * @param name 变量名
 */
void unset_env(const char* name) {
#ifdef _WIN32
    _putenv_s(name, "");
#else
    unsetenv(name);
#endif
}

/**
 * 验证日志字段清洗：空值、控制字符与 UTF-8 截断边界
 *
 * @return 0 通过
 */
int test_log_field_sanitize() {
    ASSERT_EQ(atp_rpc::sanitize_log_field(""), std::string("-"));
    ASSERT_EQ(atp_rpc::sanitize_log_field("trace-abc"), std::string("trace-abc"));
    ASSERT_EQ(atp_rpc::sanitize_log_field("a\nb\tc"), std::string("a_b_c"));

    const std::string long_trace(200, 'x');
    const std::string truncated_trace = atp_rpc::sanitize_log_field(long_trace);

    ASSERT_EQ(truncated_trace.size() <= atp_rpc::LOG_FIELD_MAX_BYTES, true);
    // 截断点落在三字节汉字中间时扩展到完整字符，输出仍是合法 UTF-8
    const std::string boundary_trace = std::string(63, 'a') + "中";

    ASSERT_EQ(atp_rpc::sanitize_log_field(boundary_trace).size(), boundary_trace.size());
    return 0;
}

/**
 * 验证 499 映射：正常结果不中断，取消与超时统一为 499
 *
 * @return 0 通过
 */
int test_interruption_mapping() {
    const atp_rpc::RpcInterruption normal =
        atp_rpc::resolve_rpc_interruption(ENGINE_OK, false, false);

    ASSERT_EQ(normal.interrupted, false);
    ASSERT_EQ(normal.log_code, 200);

    const atp_rpc::RpcInterruption client_cancel =
        atp_rpc::resolve_rpc_interruption(ENGINE_REQUEST_CANCELLED, true, false);

    ASSERT_EQ(client_cancel.interrupted, true);
    ASSERT_EQ(client_cancel.log_code, 499);
    ASSERT_EQ(static_cast<int>(client_cancel.grpc_code),
              static_cast<int>(grpc::StatusCode::CANCELLED));

    // C 层已产出结果但守卫在返回前取消，同样归入 499 且不回填结果
    const atp_rpc::RpcInterruption late_cancel =
        atp_rpc::resolve_rpc_interruption(ENGINE_OK, true, false);

    ASSERT_EQ(late_cancel.interrupted, true);
    ASSERT_EQ(late_cancel.log_code, 499);

    const atp_rpc::RpcInterruption deadline =
        atp_rpc::resolve_rpc_interruption(ENGINE_REQUEST_CANCELLED, true, true);

    ASSERT_EQ(deadline.log_code, 499);
    ASSERT_EQ(static_cast<int>(deadline.grpc_code),
              static_cast<int>(grpc::StatusCode::DEADLINE_EXCEEDED));
    return 0;
}

/**
 * 验证中断状态消息回显 traceId
 *
 * @return 0 通过
 */
int test_interruption_status() {
    const atp_rpc::RpcInterruption client_cancel =
        atp_rpc::resolve_rpc_interruption(ENGINE_REQUEST_CANCELLED, true, false);
    const grpc::Status cancel_status =
        atp_rpc::make_interruption_status(client_cancel, "trace-cancel");

    ASSERT_EQ(static_cast<int>(cancel_status.error_code()),
              static_cast<int>(grpc::StatusCode::CANCELLED));
    ASSERT_EQ(contains(cancel_status.error_message(), "traceId=trace-cancel"), true);

    const grpc::Status no_trace_status = atp_rpc::make_interruption_status(client_cancel, "");

    ASSERT_EQ(contains(no_trace_status.error_message(), "traceId="), false);
    return 0;
}

/**
 * 验证服务实现从请求读取 traceId 并写入结构化日志
 *
 * @return 0 通过
 */
int test_service_trace_echo() {
    CodeAnalysisServiceImpl service;
    grpc::ServerContext context;
    delta::engine::v1::DiffRequest diff_request;
    delta::engine::v1::DiffResponse diff_response;
    std::ostringstream diff_log;

    diff_request.set_trace_id("trace-abc");

    std::streambuf* original_stderr = std::cerr.rdbuf(diff_log.rdbuf());
    grpc::Status diff_status = service.ComputeDiff(&context, &diff_request, &diff_response);

    std::cerr.rdbuf(original_stderr);

    ASSERT_EQ(diff_status.ok(), true);
    ASSERT_EQ(diff_response.code(), 400);
    ASSERT_EQ(diff_response.file_diffs_size(), 0);
    ASSERT_EQ(contains(diff_log.str(), "name=ComputeDiff"), true);
    ASSERT_EQ(contains(diff_log.str(), "traceId=trace-abc"), true);
    ASSERT_EQ(contains(diff_log.str(), "code=400"), true);
    return 0;
}

/**
 * 验证 499 分支守卫：服务端截止时间到达后置位并映射为 499/DEADLINE_EXCEEDED
 *
 * @return 0 通过
 */
int test_timeout_guard() {
    set_env("ENGINE_RPC_TIMEOUT_MS", "1");
    {
        grpc::ServerContext timeout_context;
        atp_rpc::RequestCancelGuard timeout_guard(&timeout_context);

        std::this_thread::sleep_for(std::chrono::milliseconds(250));

        ASSERT_EQ(timeout_guard.cancelled(), true);
        ASSERT_EQ(timeout_guard.timed_out(), true);

        const atp_rpc::RpcInterruption interruption = atp_rpc::resolve_rpc_interruption(
            ENGINE_REQUEST_CANCELLED, timeout_guard.cancelled(), timeout_guard.timed_out());

        ASSERT_EQ(interruption.interrupted, true);
        ASSERT_EQ(interruption.log_code, 499);
        ASSERT_EQ(static_cast<int>(interruption.grpc_code),
                  static_cast<int>(grpc::StatusCode::DEADLINE_EXCEEDED));
    }
    unset_env("ENGINE_RPC_TIMEOUT_MS");
    return 0;
}

/**
 * 验证其余 RPC 的入参校验与健康检查字段
 *
 * @return 0 通过
 */
int test_service_basic_paths() {
    CodeAnalysisServiceImpl service;
    grpc::ServerContext context;
    delta::engine::v1::ImpactRequest impact_request;
    delta::engine::v1::ImpactResponse impact_response;

    grpc::Status impact_status =
        service.AnalyzeImpact(&context, &impact_request, &impact_response);

    ASSERT_EQ(impact_status.ok(), true);
    ASSERT_EQ(impact_response.code(), 400);
    ASSERT_EQ(impact_response.impacts_size(), 0);

    delta::engine::v1::HealthCheckRequest health_request;
    delta::engine::v1::HealthCheckResponse health_response;
    grpc::Status health_status =
        service.HealthCheck(&context, &health_request, &health_response);

    ASSERT_EQ(health_status.ok(), true);
    ASSERT_EQ(health_response.version().empty(), false);

    delta::engine::v1::ListBranchesRequest branch_request;
    delta::engine::v1::ListBranchesResponse branch_response;
    grpc::Status branch_status =
        service.ListBranches(&context, &branch_request, &branch_response);

    ASSERT_EQ(branch_status.ok(), true);
    ASSERT_EQ(branch_response.code(), 400);
    return 0;
}

/**
 * 测试入口
 *
 * @return 0 全部通过
 */
int main() {
    if (test_log_field_sanitize() != 0 || test_interruption_mapping() != 0 ||
        test_interruption_status() != 0 || test_service_trace_echo() != 0 ||
        test_timeout_guard() != 0 || test_service_basic_paths() != 0) {
        return 1;
    }

    std::printf("test_code_analysis_service：全部通过\n");
    return 0;
}
