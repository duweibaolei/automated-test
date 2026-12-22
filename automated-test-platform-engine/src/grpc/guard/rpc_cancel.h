/**
 * @file rpc_cancel.h
 * gRPC 请求取消与截止时间守卫
 * <p>
 * 轮询 ServerContext 取消状态并执行服务端截止时间，向 C 层提供取消回调。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_GRPC_GUARD_RPC_CANCEL_H
#define ATP_ENGINE_GRPC_GUARD_RPC_CANCEL_H

#include "common/config/env_config.h"
#include "types/cancel_types.h"

#include <grpcpp/grpcpp.h>

#include <atomic>
#include <chrono>
#include <thread>

/** gRPC 请求守卫与可观测性工具 */
namespace atp_rpc {

/** 默认 RPC 截止时间（毫秒） */
constexpr long long DEFAULT_RPC_TIMEOUT_MS = 120000;

/** 取消轮询间隔（毫秒） */
constexpr int CANCEL_POLL_INTERVAL_MS = 100;

/**
 * 请求取消与截止时间守卫
 * <p>
 * 客户端关闭连接或主动取消调用时 IsCancelled 会置位，同样在此中断。
 * </p>
 */
class RequestCancelGuard {
public:
    /**
     * 构造取消守卫并启动轮询线程
     *
     * @param context gRPC 上下文
     */
    explicit RequestCancelGuard(grpc::ServerContext *context)
        : context_(context),
          timeout_ms_(atp_config::read_env_integer("ENGINE_RPC_TIMEOUT_MS",
                                                   DEFAULT_RPC_TIMEOUT_MS)),
          started_at_(std::chrono::steady_clock::now()) {
        worker_ = std::thread([this]() { watch(); });
    }

    ~RequestCancelGuard() {
        stopped_.store(true);
        if (worker_.joinable()) {
            worker_.join();
        }
    }

    RequestCancelGuard(const RequestCancelGuard &) = delete;
    RequestCancelGuard &operator=(const RequestCancelGuard &) = delete;

    /**
     * 是否已取消（含超时）
     *
     * @return 已取消返回 true
     */
    bool cancelled() const { return cancelled_.load(); }

    /**
     * 是否因服务端截止时间中断
     *
     * @return 超时返回 true
     */
    bool timed_out() const { return timed_out_.load(); }

    /**
     * 已耗时毫秒
     *
     * @return 毫秒数
     */
    long long elapsed_ms() const {
        const auto delta = std::chrono::steady_clock::now() - started_at_;
        return std::chrono::duration_cast<std::chrono::milliseconds>(delta).count();
    }

    /**
     * 生成 C 层取消令牌
     *
     * @return 取消令牌
     */
    AtpCancelToken token() {
        AtpCancelToken token;

        token.check = &RequestCancelGuard::cancel_check;
        token.user = this;
        return token;
    }

    /**
     * C 层取消回调
     *
     * @param user 守卫实例
     * @return 非 0 表示已取消
     */
    static int cancel_check(void *user) {
        auto *guard = static_cast<RequestCancelGuard *>(user);

        return guard != nullptr && guard->cancelled() ? 1 : 0;
    }

private:
    /** 轮询取消状态与截止时间 */
    void watch() {
        while (!stopped_.load()) {
            std::this_thread::sleep_for(std::chrono::milliseconds(CANCEL_POLL_INTERVAL_MS));
            if (stopped_.load()) {
                return;
            }
            if (context_ != nullptr && context_->IsCancelled()) {
                cancelled_.store(true);
                return;
            }
            if (elapsed_ms() >= timeout_ms_) {
                timed_out_.store(true);
                cancelled_.store(true);
                return;
            }
        }
    }

    grpc::ServerContext *context_;
    long long timeout_ms_;
    std::chrono::steady_clock::time_point started_at_;
    std::atomic<bool> stopped_{false};
    std::atomic<bool> cancelled_{false};
    std::atomic<bool> timed_out_{false};
    std::thread worker_;
};

} // namespace atp_rpc

#endif /* ATP_ENGINE_GRPC_GUARD_RPC_CANCEL_H */
