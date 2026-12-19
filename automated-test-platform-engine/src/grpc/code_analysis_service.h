/**
 * @file code_analysis_service.h
 * CodeAnalysisService 实现声明
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_CODE_ANALYSIS_SERVICE_H
#define ATP_ENGINE_CODE_ANALYSIS_SERVICE_H

#include "code_analysis.grpc.pb.h"

/**
 * CodeAnalysisService 实现类
 * <p>
 * 只负责 proto 请求到 C 业务结果的字段映射。
 * </p>
 */
class CodeAnalysisServiceImpl final
    : public delta::engine::v1::CodeAnalysisService::Service {
public:
    /**
     * 计算代码差异
     *
     * @param context gRPC 上下文
     * @param request 差异计算请求
     * @param response 差异计算响应
     * @return gRPC 状态
     */
    grpc::Status ComputeDiff(
        grpc::ServerContext* context,
        const delta::engine::v1::DiffRequest* request,
        delta::engine::v1::DiffResponse* response) override;

    /**
     * 分析影响范围
     *
     * @param context gRPC 上下文
     * @param request 影响分析请求
     * @param response 影响分析响应
     * @return gRPC 状态
     */
    grpc::Status AnalyzeImpact(
        grpc::ServerContext* context,
        const delta::engine::v1::ImpactRequest* request,
        delta::engine::v1::ImpactResponse* response) override;

    /**
     * 健康检查
     *
     * @param context gRPC 上下文
     * @param request 健康检查请求
     * @param response 健康检查响应
     * @return gRPC 状态
     */
    grpc::Status HealthCheck(
        grpc::ServerContext* context,
        const delta::engine::v1::HealthCheckRequest* request,
        delta::engine::v1::HealthCheckResponse* response) override;

    /**
     * 枚举仓库远端分支
     *
     * @param context gRPC 上下文
     * @param request 分支枚举请求
     * @param response 分支枚举响应
     * @return gRPC 状态
     */
    grpc::Status ListBranches(
        grpc::ServerContext* context,
        const delta::engine::v1::ListBranchesRequest* request,
        delta::engine::v1::ListBranchesResponse* response) override;
};

#endif /* ATP_ENGINE_CODE_ANALYSIS_SERVICE_H */
