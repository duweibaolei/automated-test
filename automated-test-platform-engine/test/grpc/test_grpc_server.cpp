/**
 * @file test_grpc_server.cpp
 * gRPC 服务编译验证测试
 *
 * 骨架阶段仅验证 gRPC 生成代码与依赖可正确编译链接。
 *
 * @Author ByDWL
 */

#include <iostream>

#include "code_analysis.grpc.pb.h"

/**
 * 测试入口
 *
 * @return 0 全部通过
 */
int main() {
    delta::engine::v1::HealthCheckResponse response;
    response.set_healthy(true);
    response.set_version("compile-check");

    std::cout << "test_grpc_server：编译验证通过（版本="
              << response.version() << "）" << std::endl;
    std::cout << "test_grpc_server：全部通过" << std::endl;
    return 0;
}
