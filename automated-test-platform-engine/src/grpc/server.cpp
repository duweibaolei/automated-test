/**
 * @file server.cpp
 * gRPC 服务器启动实现
 * <p>
 * 只负责构建 ServerBuilder、注册服务、监听以及默认运行时启停，不包含业务映射。
 * </p>
 *
 * @Author ByDWL
 */

#include "grpc_server.h"

#include "code_analysis_service.h"
#include "common/config/env_config.h"
#include "runtime/engine_runtime.h"

#include <grpcpp/grpcpp.h>
#include <grpcpp/security/server_credentials.h>

#include <iostream>
#include <memory>
#include <string>

namespace {

/** 默认接收消息上限（16 MiB） */
constexpr int DEFAULT_MAX_RECEIVE_MESSAGE_BYTES = 16 * 1024 * 1024;

/** 默认发送消息上限（64 MiB） */
constexpr int DEFAULT_MAX_SEND_MESSAGE_BYTES = 64 * 1024 * 1024;

} // namespace

/**
 * 启动 gRPC 服务器
 *
 * @param port 监听端口
 * @param use_tls 是否启用 TLS
 * @return 0 正常退出，非0 异常
 */
int run_grpc_server(int port, bool use_tls) {
    const std::string server_address = "0.0.0.0:" + std::to_string(port);

    CodeAnalysisServiceImpl service;

    grpc::ServerBuilder builder;

    /* TLS 未实现时快速失败
     * 本构建不支持 TLS，若配置要求 TLS 则直接拒绝启动，避免"以为加密、实际明文"。
     * 未设置 ENGINE_USE_TLS 时按明文启动，并在日志中明确标注传输方式。 */
    if (use_tls) {
        std::cerr << "[错误] 当前构建不支持 TLS，拒绝在 "
                  << server_address << " 上启动。请取消设置 ENGINE_USE_TLS 后以明文模式运行。"
                  << std::endl;
        return 1;
    }
    if (engine_runtime_initialize_default() != 0) {
        std::cerr << "[错误] 引擎业务模块初始化失败，拒绝启动。" << std::endl;
        return 1;
    }

    builder.AddListeningPort(server_address, grpc::InsecureServerCredentials());
    // gRPC 默认接收上限 4 MiB，大仓库请求或补丁响应会被静默截断为错误
    const int max_receive = static_cast<int>(
        atp_config::read_env_integer("ENGINE_MAX_RECEIVE_MESSAGE_BYTES",
                                     DEFAULT_MAX_RECEIVE_MESSAGE_BYTES));
    const int max_send = static_cast<int>(
        atp_config::read_env_integer("ENGINE_MAX_SEND_MESSAGE_BYTES",
                                     DEFAULT_MAX_SEND_MESSAGE_BYTES));

    builder.SetMaxReceiveMessageSize(max_receive);
    builder.SetMaxSendMessageSize(max_send);
    builder.RegisterService(&service);

    std::unique_ptr<grpc::Server> server(builder.BuildAndStart());
    if (!server) {
        engine_runtime_shutdown_default();
        std::cerr << "[错误] 无法启动 gRPC 服务器，监听地址：" << server_address << std::endl;
        return 1;
    }

    std::cout << "AutomatedTestPlatform 引擎正在监听 " << server_address
              << "（传输方式：明文，接收上限：" << max_receive
              << " 字节，发送上限：" << max_send << " 字节）" << std::endl;

    server->Wait();
    engine_runtime_shutdown_default();
    return 0;
}
