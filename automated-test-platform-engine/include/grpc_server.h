/**
 * @file grpc_server.h
 * gRPC 服务头文件
 * <p>
 * 声明 gRPC 服务器启动函数，供 main.cpp 调用。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_GRPC_SERVER_H
#define ATP_ENGINE_GRPC_SERVER_H

#ifdef __cplusplus
extern "C" {
#endif

#ifdef __cplusplus

/**
 * 启动 gRPC 服务器
 * <p>
 * 从环境变量读取配置：
 * - ENGINE_PORT: 监听端口，默认 9090
 * - ENGINE_USE_TLS: 是否启用 TLS，默认 false
 * </p>
 *
 * @param port 监听端口
 * @param use_tls 是否启用 TLS
 * @return 0 正常退出，非0 异常
 */
int run_grpc_server(int port, bool use_tls);

#endif /* __cplusplus */

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_GRPC_SERVER_H */
