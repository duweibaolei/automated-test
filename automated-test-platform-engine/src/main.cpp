/**
 * @file main.cpp
 * AutomatedTestPlatform C 引擎入口
 * <p>
 * 只负责读取配置、打印启动信息并启动服务器。
 * </p>
 *
 * @Author ByDWL
 */

#include "engine_version.h"
#include "grpc_server.h"
#include "types/engine_config.h"

#include <iostream>

#if defined(_WIN32)
#include <windows.h>
#endif

/**
 * 程序入口
 *
 * @return 0 正常退出
 */
int main() {
#if defined(_WIN32)
  // Windows 控制台默认使用本地代码页，切换为 UTF-8 避免中文启动信息乱码
  SetConsoleOutputCP(CP_UTF8);
#endif
  const auto [port, use_tls] = load_engine_config();

  std::cout << "========================================" << std::endl;
  std::cout << "AutomatedTestPlatform 引擎 v" << ATP_ENGINE_VERSION
            << std::endl;
  std::cout << "端口：" << port << std::endl;
  std::cout << "TLS：" << (use_tls ? "已请求（不支持）" : "已停用")
            << std::endl;
  std::cout << "========================================" << std::endl;

  return run_grpc_server(port, use_tls);

}
