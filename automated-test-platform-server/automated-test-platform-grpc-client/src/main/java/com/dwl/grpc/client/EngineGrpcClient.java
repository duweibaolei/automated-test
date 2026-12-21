package com.dwl.grpc.client;

import com.dwl.common.enums.code_analysis.engine.EngineRpcMethod;
import com.dwl.grpc.client.engine.*;
import com.dwl.grpc.client.exception.EngineCallFailedException;
import com.dwl.grpc.client.exception.EngineNotImplementedException;
import com.dwl.grpc.client.exception.EngineUnavailableException;
import com.dwl.grpc.client.rpc.EngineRpcInvoker;
import com.dwl.grpc.engine.*;
import io.grpc.ManagedChannel;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static com.dwl.common.constant.code_analysis.EngineRpcConstant.GRPC_SHUTDOWN_TIMEOUT_SECONDS;

/**
 * C 引擎 gRPC 客户端
 * <p>
 * 封装 C 引擎的 4 个 RPC: ComputeDiff
 * 对外只暴露与传输无关的查询/结果类型，protobuf 映射由 {@link EngineProtoMapper} 承担，
 * 通道、TLS 与重试策略由 {@link EngineChannelFactory} 承担
 * 连接地址、TLS 开关、调用超时与原生重试策略全部来自 {@link EngineGrpcProperties}
 * 传输层失败统一转换为 {@link EngineUnavailableException}；ComputeDiff 与 AnalyzeImpact 都会校验响应业务码，
 * 501 转换为 {@link EngineNotImplementedException}，其它非 200 转换为 {@link EngineCallFailedException}，
 * 避免把引擎未实现或业务失败当成空差异/空影响范围继续往下走
 * 所有异常都交由上层决定是否降级，重试耗尽后仍抛出同一异常，不会绕过上层 fallback 路径
 * ComputeDiff 与 AnalyzeImpact 按调用生成链路追踪标识 traceId 并随请求下发，
 * 失败日志输出同一 traceId，便于与引擎侧结构化日志关联；调用方可在查询对象中传入已有 traceId
 *
 * @Author ByDWL
 */
@Slf4j
@Schema(description = """
        C 引擎 gRPC 客户端
        
        封装 C 引擎的 4 个 RPC: ComputeDiff
        对外只暴露与传输无关的查询/结果类型，protobuf 映射由 {@link EngineProtoMapper} 承担，
        通道、TLS 与重试策略由 {@link EngineChannelFactory} 承担。
        连接地址、TLS 开关、调用超时与原生重试策略全部来自 {@link EngineGrpcProperties}。
        传输层失败统一转换为 {@link EngineUnavailableException}；ComputeDiff 与 AnalyzeImpact 都会校验响应业务码，
        501 转换为 {@link EngineNotImplementedException}，其它非 200 转换为 {@link EngineCallFailedException}，
        避免把引擎未实现或业务失败当成空差异/空影响范围继续往下走。
        所有异常都交由上层决定是否降级，重试耗尽后仍抛出同一异常，不会绕过上层 fallback 路径。
        ComputeDiff 与 AnalyzeImpact 按调用生成链路追踪标识 traceId 并随请求下发，
        失败日志输出同一 traceId，便于与引擎侧结构化日志关联；调用方可在查询对象中传入已有 traceId。
        """)
public class EngineGrpcClient implements AutoCloseable {

    /**
     * 客户端配置
     */
    private final EngineGrpcProperties properties;

    /**
     * 底层通道
     */
    private final ManagedChannel channel;

    /**
     * 阻塞式 Stub
     */
    private final CodeAnalysisServiceGrpc.CodeAnalysisServiceBlockingStub blockingStub;

    /**
     * 构造客户端
     * <p>
     * 创建通道时不会建立实际连接，首次调用才建连
     *
     * @param properties 客户端配置
     */
    public EngineGrpcClient(EngineGrpcProperties properties) {
        this.properties = properties;
        this.channel = EngineChannelFactory.buildChannel(properties);
        this.blockingStub = CodeAnalysisServiceGrpc.newBlockingStub(channel);
        log.info("引擎 gRPC 客户端已初始化：target={}:{}，tls={}，deadline={}ms",
                properties.getHost(), properties.getPort(), properties.isUseTls(),
                properties.getDeadlineMillis());
    }

    /**
     * 解析链路追踪标识
     * <p>
     * 调用方已提供时原样透传，未提供时按调用生成 32 位十六进制标识
     *
     * @param suppliedTraceId 调用方提供的追踪标识
     * @return 追踪标识
     */
    private static String resolveTraceId(String suppliedTraceId) {
        if (!Objects.isNull(suppliedTraceId) && !suppliedTraceId.isBlank()) {
            return suppliedTraceId.trim();
        }
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 计算代码差异
     * <p>
     * 对外只暴露与传输无关的查询和结果类型，protobuf 映射全部收在本模块内
     *
     * @param query 差异查询
     * @return 差异结果
     * @throws EngineNotImplementedException 引擎返回 501
     * @throws EngineCallFailedException     引擎返回其它非 200 业务码
     */
    public EngineDiffResult computeDiff(EngineDiffQuery query) {
        String traceId = resolveTraceId(query.traceId());
        DiffRequest request = EngineProtoMapper.toDiffRequest(query, traceId);
        DiffResponse response = EngineRpcInvoker.invoke(
                EngineRpcMethod.COMPUTE_DIFF.getCode(), traceId,
                () -> stubWithDeadline().computeDiff(request),
                DiffResponse::getCode,
                DiffResponse::getMessage);
        return EngineProtoMapper.toDiffResult(response);
    }

    /**
     * 分析影响范围
     * <p>
     * 业务码 501 表示引擎未实现该能力，其它非 200 表示引擎业务失败，二者都不作为成功返回
     * 对外只暴露与传输无关的查询和结果类型，protobuf 映射全部收在本模块内
     *
     * @param query 影响分析查询
     * @return 影响分析结果
     * @throws EngineNotImplementedException 引擎返回 501
     * @throws EngineCallFailedException     引擎返回其它非 200 业务码
     * @throws EngineUnavailableException    传输层失败
     */
    public EngineImpactResult analyzeImpact(EngineImpactQuery query) {
        String traceId = resolveTraceId(query.traceId());
        ImpactRequest request = EngineProtoMapper.toImpactRequest(query, traceId);
        ImpactResponse response = EngineRpcInvoker.invoke(
                EngineRpcMethod.ANALYZE_IMPACT.getCode(), traceId,
                () -> stubWithDeadline().analyzeImpact(request),
                ImpactResponse::getCode,
                ImpactResponse::getMessage);
        return EngineProtoMapper.toImpactResult(response);
    }

    /**
     * 枚举仓库远端分支
     * <p>
     * 业务码 501 表示引擎未启用分支枚举能力，其它非 200 表示引擎业务失败，
     * 二者都不作为成功的空分支列表返回
     *
     * @param query 分支枚举查询
     * @return 分支枚举结果
     * @throws EngineNotImplementedException 引擎返回 501
     * @throws EngineCallFailedException     引擎返回其它非 200 业务码
     * @throws EngineUnavailableException    传输层失败
     */
    public EngineBranchList listBranches(EngineBranchQuery query) {
        ListBranchesRequest request = EngineProtoMapper.toListBranchesRequest(query);
        ListBranchesResponse response = EngineRpcInvoker.invoke(
                EngineRpcMethod.LIST_BRANCHES.getCode(), null,
                () -> stubWithDeadline().listBranches(request),
                ListBranchesResponse::getCode,
                ListBranchesResponse::getMessage);
        return EngineProtoMapper.toBranchList(response);
    }

    /**
     * 健康检查
     *
     * @return 健康检查响应
     */
    public HealthCheckResponse healthCheck() {
        return EngineRpcInvoker.invokeTransport(
                EngineRpcMethod.HEALTH_CHECK.getCode(), null,
                () -> stubWithDeadline().healthCheck(HealthCheckRequest.getDefaultInstance()));
    }

    /**
     * 关闭通道
     */
    @Override
    public void close() {
        channel.shutdown();
        try {
            if (!channel.awaitTermination(GRPC_SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                channel.shutdownNow();
            }
        } catch (InterruptedException exception) {
            channel.shutdownNow();
            Thread.currentThread().interrupt();
        }
        log.info("引擎 gRPC 客户端已关闭：target={}:{}",
                properties.getHost(), properties.getPort());
    }

    /**
     * 构建带超时的 Stub
     *
     * @return 带超时的 Stub
     */
    private CodeAnalysisServiceGrpc.CodeAnalysisServiceBlockingStub stubWithDeadline() {
        return blockingStub.withDeadlineAfter(properties.getDeadlineMillis(), TimeUnit.MILLISECONDS);
    }
}