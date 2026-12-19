/**
 * @file code_analysis_service.cpp
 * CodeAnalysisService 实现
 * <p>
 * 只负责 4 个 RPC 的参数转发与字段映射，不负责服务器启动。
 * </p>
 *
 * @Author ByDWL
 */

#include "code_analysis_service.h"

#include "bridge.h"
#include "common/engine_status.h"
#include "result_free.h"
#include "rpc_guard.h"

#include <iostream>
#include <string>
#include <vector>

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
 * <p>
 * 只记录可定位请求的字段与结果，不记录仓库地址与凭证，避免凭据进入日志；
 * traceId 由请求回显，便于与 Java 侧失败日志关联。
 * </p>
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
    std::cerr << format_rpc_log_line(rpc, trace_id, repo_id, branch, revision, elapsed_ms, code,
                                     item_count, cancelled, timed_out, status)
              << std::endl;
}

} // namespace

grpc::Status CodeAnalysisServiceImpl::ComputeDiff(
    grpc::ServerContext* context,
    const delta::engine::v1::DiffRequest* request,
    delta::engine::v1::DiffResponse* response) {

    const std::string trace_id = request->trace_id();

    // 客户端在处理器开始前已取消或关闭连接时直接按 499 返回，不再占用配额与克隆
    if (context != nullptr && context->IsCancelled()) {
        const RpcInterruption interruption =
            resolve_rpc_interruption(ENGINE_REQUEST_CANCELLED, true, false);
        const grpc::Status status = make_interruption_status(interruption, trace_id);

        log_rpc_finished("ComputeDiff", trace_id, request->repo_id(), request->branch(),
                         request->end_commit(), 0, interruption.log_code, 0, true, false, status);
        return status;
    }

    if (!try_acquire_request_quota()) {
        return grpc::Status(grpc::StatusCode::RESOURCE_EXHAUSTED, "引擎并发已满，请稍后重试");
    }
    RequestQuotaGuard quota(true);
    RequestCancelGuard guard(context);

    AtpCancelToken cancel_token = guard.token();
    DiffResult result = bridge_compute_diff_cancelable(
        request->repo_id(),
        request->repo_url().c_str(),
        request->branch().c_str(),
        request->start_commit().c_str(),
        request->end_commit().c_str(),
        request->credential_type().c_str(),
        request->credential_key().c_str(),
        &cancel_token
    );

    // 取消或超时统一进入 499 分支：不再回填结果，直接以 gRPC 状态终止
    const RpcInterruption interruption =
        resolve_rpc_interruption(result.code, guard.cancelled(), guard.timed_out());

    if (interruption.interrupted) {
        const grpc::Status status = make_interruption_status(interruption, trace_id);

        log_rpc_finished("ComputeDiff", trace_id, request->repo_id(), request->branch(),
                         request->end_commit(), guard.elapsed_ms(), interruption.log_code, 0, true,
                         guard.timed_out(), status);
        diff_result_free(&result);
        return status;
    }

    response->set_code(result.code);
    response->set_message(result.message != nullptr ? result.message : "");
    response->set_patch_truncated(result.patch_truncated != 0);

    for (int index = 0; index < result.file_diff_count; ++index) {
        const ::FileDiff& source = result.file_diffs[index];
        delta::engine::v1::FileDiff* target = response->add_file_diffs();
        target->set_file_path(source.file_path != nullptr ? source.file_path : "");
        target->set_change_type(source.change_type != nullptr ? source.change_type : "");
        target->set_additions(source.additions);
        target->set_deletions(source.deletions);
        // 按实际长度拷贝补丁，避免依赖补丁内部的 NUL 终止
        if (source.patch != nullptr && source.patch_length > 0) {
            target->set_patch(std::string(source.patch, static_cast<size_t>(source.patch_length)));
        }
        target->set_patch_truncated(source.patch_truncated != 0);
        for (int line = 0; line < source.changed_line_count; ++line) {
            target->add_changed_lines(source.changed_lines[line]);
        }
        for (int line = 0; line < source.added_line_count; ++line) {
            target->add_added_lines(source.added_lines[line]);
        }
        for (int line = 0; line < source.removed_line_count; ++line) {
            target->add_removed_lines(source.removed_lines[line]);
        }
    }

    const int diff_count = result.file_diff_count;
    const int diff_code = result.code;

    diff_result_free(&result);
    log_rpc_finished("ComputeDiff", trace_id, request->repo_id(), request->branch(),
                     request->end_commit(), guard.elapsed_ms(), diff_code, diff_count, false, false,
                     grpc::Status::OK);
    return grpc::Status::OK;
}

grpc::Status CodeAnalysisServiceImpl::AnalyzeImpact(
    grpc::ServerContext* context,
    const delta::engine::v1::ImpactRequest* request,
    delta::engine::v1::ImpactResponse* response) {

    const std::string trace_id = request->trace_id();

    // 客户端在处理器开始前已取消或关闭连接时直接按 499 返回，不再占用配额与克隆
    if (context != nullptr && context->IsCancelled()) {
        const RpcInterruption interruption =
            resolve_rpc_interruption(ENGINE_REQUEST_CANCELLED, true, false);
        const grpc::Status status = make_interruption_status(interruption, trace_id);

        log_rpc_finished("AnalyzeImpact", trace_id, request->repo_id(), request->branch(),
                         request->end_commit(), 0, interruption.log_code, 0, true, false, status);
        return status;
    }

    if (!try_acquire_request_quota()) {
        return grpc::Status(grpc::StatusCode::RESOURCE_EXHAUSTED, "引擎并发已满，请稍后重试");
    }
    RequestQuotaGuard quota(true);
    RequestCancelGuard guard(context);

    std::vector<ImpactChangedFile> changed_files;
    std::vector<std::vector<int>> added_storage;
    std::vector<std::vector<int>> removed_storage;

    // 兼容规则：changed_file_details 非空时以它为变更种子并忽略 changed_files
    if (request->changed_file_details_size() > 0) {
        const int count = request->changed_file_details_size();

        changed_files.reserve(static_cast<size_t>(count));
        added_storage.resize(static_cast<size_t>(count));
        removed_storage.resize(static_cast<size_t>(count));
        for (int index = 0; index < count; ++index) {
            const auto& file = request->changed_file_details(index);

            added_storage[static_cast<size_t>(index)].assign(file.added_lines().begin(),
                                                             file.added_lines().end());
            removed_storage[static_cast<size_t>(index)].assign(file.removed_lines().begin(),
                                                               file.removed_lines().end());

            ImpactChangedFile entry;
            entry.file_path = file.file_path().c_str();
            entry.added_lines = added_storage[static_cast<size_t>(index)].data();
            entry.added_line_count = static_cast<int>(added_storage[static_cast<size_t>(index)].size());
            entry.removed_lines = removed_storage[static_cast<size_t>(index)].data();
            entry.removed_line_count =
                static_cast<int>(removed_storage[static_cast<size_t>(index)].size());
            changed_files.push_back(entry);
        }
    } else {
        changed_files.reserve(static_cast<size_t>(request->changed_files_size()));
        for (const auto& file : request->changed_files()) {
            ImpactChangedFile entry;
            entry.file_path = file.c_str();
            entry.added_lines = nullptr;
            entry.added_line_count = 0;
            entry.removed_lines = nullptr;
            entry.removed_line_count = 0;
            changed_files.push_back(entry);
        }
    }

    AtpCancelToken cancel_token = guard.token();
    ImpactResult result = bridge_analyze_impact_cancelable(
        request->repo_id(),
        request->repo_url().c_str(),
        request->branch().c_str(),
        request->end_commit().c_str(),
        changed_files.data(),
        static_cast<int>(changed_files.size()),
        request->credential_type().c_str(),
        request->credential_key().c_str(),
        &cancel_token
    );

    // 取消或超时统一进入 499 分支：不再回填结果，直接以 gRPC 状态终止
    const RpcInterruption interruption =
        resolve_rpc_interruption(result.code, guard.cancelled(), guard.timed_out());

    if (interruption.interrupted) {
        const grpc::Status status = make_interruption_status(interruption, trace_id);

        log_rpc_finished("AnalyzeImpact", trace_id, request->repo_id(), request->branch(),
                         request->end_commit(), guard.elapsed_ms(), interruption.log_code, 0, true,
                         guard.timed_out(), status);
        impact_result_free(&result);
        return status;
    }

    response->set_code(result.code);
    response->set_message(result.message != nullptr ? result.message : "");

    for (int index = 0; index < result.impact_count; ++index) {
        const ::ScopeImpact& source = result.impacts[index];
        delta::engine::v1::ScopeImpact* target = response->add_impacts();
        target->set_scope_type(source.scope_type != nullptr ? source.scope_type : "");
        target->set_scope_name(source.scope_name != nullptr ? source.scope_name : "");
        target->set_scope_path(source.scope_path != nullptr ? source.scope_path : "");
        target->set_impact_kind(source.impact_kind != nullptr ? source.impact_kind : "");
        target->set_evidence(source.evidence != nullptr ? source.evidence : "");
        for (int file = 0; file < source.related_file_count; ++file) {
            target->add_related_files(
                source.related_files[file] != nullptr ? source.related_files[file] : "");
        }
    }

    const int impact_count = result.impact_count;
    const int impact_code = result.code;

    impact_result_free(&result);
    log_rpc_finished("AnalyzeImpact", trace_id, request->repo_id(), request->branch(),
                     request->end_commit(), guard.elapsed_ms(), impact_code, impact_count, false,
                     false, grpc::Status::OK);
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
        request->repo_url().c_str(),
        request->credential_type().c_str(),
        request->credential_key().c_str()
    );

    response->set_code(result.code);
    response->set_message(result.message != nullptr ? result.message : "");

    for (int index = 0; index < result.branch_count; ++index) {
        const ::BranchInfo& source = result.branches[index];
        delta::engine::v1::BranchInfo* target = response->add_branches();
        target->set_name(source.name != nullptr ? source.name : "");
        target->set_is_default(source.is_default != 0);
    }

    branch_list_result_free(&result);
    return grpc::Status::OK;
}
