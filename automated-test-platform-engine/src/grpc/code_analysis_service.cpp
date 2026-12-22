/**
 * @file code_analysis_service.cpp
 * CodeAnalysisService 实现
 * <p>
 * 只负责 RPC 守卫、取消/超时分支与统一日志编排；proto 字段映射由
 * mapping/proto_mapper 负责，底层调用统一经 bridge 进入引擎调度入口。
 * </p>
 *
 * @Author ByDWL
 */

#include "code_analysis_service.h"

#include "bridge.h"
#include "common/engine_status.h"
#include "grpc/guard/rpc_cancel.h"
#include "grpc/guard/rpc_interruption.h"
#include "grpc/guard/rpc_observability.h"
#include "grpc/guard/rpc_quota.h"
#include "grpc/mapping/proto_mapper.h"
#include "result_free.h"

#include <iostream>
#include <string>

namespace {

using atp_rpc::format_rpc_log_line;
using atp_rpc::make_interruption_status;
using atp_rpc::RequestCancelGuard;
using atp_rpc::RequestQuotaGuard;
using atp_rpc::resolve_rpc_interruption;
using atp_rpc::RpcInterruption;
using atp_rpc::try_acquire_request_quota;

/**
 * 输出结构化 RPC 完成日志
 *
 * @param rpc RPC 名称
 * @param trace_id 请求携带的链路追踪标识
 * @param repo_id 仓库 ID
 * @param branch 分支
 * @param revision 目标修订
 * @param elapsed_ms 已耗时毫秒
 * @param code 引擎结果码
 * @param item_count 产出条目数
 * @param cancelled 是否已取消
 * @param timed_out 是否因服务端截止时间中断
 * @param status gRPC 状态
 */
void log_rpc_finished(const char* rpc, const std::string& trace_id, long long repo_id,
                      const std::string& branch, const std::string& revision,
                      long long elapsed_ms, int code, int item_count, bool cancelled,
                      bool timed_out, const grpc::Status& status) {
    std::cerr << format_rpc_log_line(rpc, trace_id, repo_id, branch, revision, elapsed_ms,
                                     code, item_count, cancelled, timed_out, status)
              << std::endl;
}

/**
 * 构造客户端在处理器开始前已取消时的中断状态
 *
 * @param rpc RPC 名称
 * @param trace_id 请求链路追踪标识
 * @param repo_id 仓库 ID
 * @param branch 分支
 * @param revision 目标修订
 * @return 499 中断状态
 */
grpc::Status reply_pre_cancelled(const char* rpc, const std::string& trace_id,
                                 long long repo_id, const std::string& branch,
                                 const std::string& revision) {
    const RpcInterruption interruption =
        resolve_rpc_interruption(ENGINE_REQUEST_CANCELLED, true, false);
    const grpc::Status status = make_interruption_status(interruption, trace_id);

    log_rpc_finished(rpc, trace_id, repo_id, branch, revision, 0,
                     interruption.log_code, 0, true, false, status);
    return status;
}

/**
 * 构造取消/超时中断状态并输出日志
 *
 * @param rpc RPC 名称
 * @param request 请求对象
 * @param trace_id 请求链路追踪标识
 * @param result_code 引擎结果码
 * @param guard 取消守卫
 * @return 中断状态
 */
template <typename Request>
grpc::Status reply_interrupted(const char* rpc, const Request& request,
                               const std::string& trace_id, int result_code,
                               const RequestCancelGuard& guard) {
    const RpcInterruption interruption =
        resolve_rpc_interruption(result_code, guard.cancelled(), guard.timed_out());
    const grpc::Status status = make_interruption_status(interruption, trace_id);

    log_rpc_finished(rpc, trace_id, request.repo_id(), request.branch(),
                     request.end_commit(), guard.elapsed_ms(), interruption.log_code,
                     0, true, guard.timed_out(), status);
    return status;
}

} // namespace

grpc::Status CodeAnalysisServiceImpl::ComputeDiff(
    grpc::ServerContext* context,
    const delta::engine::v1::DiffRequest* request,
    delta::engine::v1::DiffResponse* response) {
    const std::string trace_id = request->trace_id();

    // 客户端在处理器开始前已取消或关闭连接时直接按 499 返回，不再占用配额与克隆
    if (context != nullptr && context->IsCancelled()) {
        return reply_pre_cancelled("ComputeDiff", trace_id, request->repo_id(),
                                   request->branch(), request->end_commit());
    }
    if (!try_acquire_request_quota()) {
        return grpc::Status(grpc::StatusCode::RESOURCE_EXHAUSTED, "引擎并发已满，请稍后重试");
    }
    RequestQuotaGuard quota(true);
    RequestCancelGuard guard(context);
    AtpCancelToken cancel_token = guard.token();
    DiffResult result = bridge_compute_diff_cancelable(
        request->repo_id(), request->repo_url().c_str(), request->branch().c_str(),
        request->start_commit().c_str(), request->end_commit().c_str(),
        request->credential_type().c_str(), request->credential_key().c_str(),
        &cancel_token);
    const RpcInterruption interruption =
        resolve_rpc_interruption(result.code, guard.cancelled(), guard.timed_out());

    // 取消或超时统一进入 499 分支：不再回填结果，直接以 gRPC 状态终止
    if (interruption.interrupted) {
        const grpc::Status status = reply_interrupted("ComputeDiff", *request, trace_id,
                                                      result.code, guard);

        diff_result_free(&result);
        return status;
    }
    atp_proto::fill_diff_response(result, response);
    const int diff_count = result.file_diff_count;
    const int diff_code = result.code;

    diff_result_free(&result);
    log_rpc_finished("ComputeDiff", trace_id, request->repo_id(), request->branch(),
                     request->end_commit(), guard.elapsed_ms(), diff_code, diff_count,
                     false, false, grpc::Status::OK);
    return grpc::Status::OK;
}

grpc::Status CodeAnalysisServiceImpl::AnalyzeImpact(
    grpc::ServerContext* context,
    const delta::engine::v1::ImpactRequest* request,
    delta::engine::v1::ImpactResponse* response) {
    const std::string trace_id = request->trace_id();

    // 客户端在处理器开始前已取消或关闭连接时直接按 499 返回，不再占用配额与克隆
    if (context != nullptr && context->IsCancelled()) {
        return reply_pre_cancelled("AnalyzeImpact", trace_id, request->repo_id(),
                                   request->branch(), request->end_commit());
    }
    if (!try_acquire_request_quota()) {
        return grpc::Status(grpc::StatusCode::RESOURCE_EXHAUSTED, "引擎并发已满，请稍后重试");
    }
    RequestQuotaGuard quota(true);
    RequestCancelGuard guard(context);
    atp_proto::ImpactRequestStorage storage;
    AtpCancelToken cancel_token;

    atp_proto::unpack_impact_request(*request, &storage);
    cancel_token = guard.token();
    ImpactResult result = bridge_analyze_impact_cancelable(
        request->repo_id(), request->repo_url().c_str(), request->branch().c_str(),
        request->end_commit().c_str(), storage.entries.data(),
        static_cast<int>(storage.entries.size()), request->credential_type().c_str(),
        request->credential_key().c_str(), &cancel_token);
    const RpcInterruption interruption =
        resolve_rpc_interruption(result.code, guard.cancelled(), guard.timed_out());

    // 取消或超时统一进入 499 分支：不再回填结果，直接以 gRPC 状态终止
    if (interruption.interrupted) {
        const grpc::Status status = reply_interrupted("AnalyzeImpact", *request, trace_id,
                                                      result.code, guard);

        impact_result_free(&result);
        return status;
    }
    atp_proto::fill_impact_response(result, response);
    const int impact_count = result.impact_count;
    const int impact_code = result.code;

    impact_result_free(&result);
    log_rpc_finished("AnalyzeImpact", trace_id, request->repo_id(), request->branch(),
                     request->end_commit(), guard.elapsed_ms(), impact_code,
                     impact_count, false, false, grpc::Status::OK);
    return grpc::Status::OK;
}

grpc::Status CodeAnalysisServiceImpl::HealthCheck(
    grpc::ServerContext* /* context */,
    const delta::engine::v1::HealthCheckRequest* /* request */,
    delta::engine::v1::HealthCheckResponse* response) {
    const HealthResult health = bridge_health_check();

    response->set_healthy(health.healthy != 0);
    response->set_version(health.version != nullptr ? health.version : "未知");

    // 契约暂只有 healthy/version，原因写入引擎日志供运维定位
    if (health.healthy == 0) {
        std::cerr << "[警告] 引擎健康检查未通过："
                  << (health.reason != nullptr ? health.reason : "原因未知")
                  << std::endl;
    }
    return grpc::Status::OK;
}

grpc::Status CodeAnalysisServiceImpl::ListBranches(
    grpc::ServerContext* /* context */,
    const delta::engine::v1::ListBranchesRequest* request,
    delta::engine::v1::ListBranchesResponse* response) {
    BranchListResult result = bridge_list_branches(
        request->repo_url().c_str(), request->credential_type().c_str(),
        request->credential_key().c_str());

    atp_proto::fill_branch_response(result, response);
    branch_list_result_free(&result);
    return grpc::Status::OK;
}
