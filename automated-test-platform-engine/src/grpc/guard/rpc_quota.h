/**
 * @file rpc_quota.h
 * gRPC 并发请求配额守卫
 * <p>
 * 只负责并发在跑请求计数与上限判断，不涉及取消、超时与日志格式。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_GRPC_GUARD_RPC_QUOTA_H
#define ATP_ENGINE_GRPC_GUARD_RPC_QUOTA_H

#include "common/config/env_config.h"

#include <atomic>
#include <mutex>

/** gRPC 请求守卫与可观测性工具 */
namespace atp_rpc {

/** 默认并发 RPC 上限 */
constexpr int DEFAULT_MAX_CONCURRENT_REQUESTS = 4;

/** 进程内在跑 RPC 数 */
inline std::atomic<int> g_in_flight_requests{0};

/** 在跑 RPC 数读写锁 */
inline std::mutex g_quota_mutex;

/**
 * 尝试占用一个并发配额
 *
 * @return 成功返回 true，已达上限返回 false
 */
inline bool try_acquire_request_quota() {
    const auto limit = static_cast<int>(atp_config::read_env_integer(
        "ENGINE_MAX_CONCURRENT_REQUESTS", DEFAULT_MAX_CONCURRENT_REQUESTS));
    std::lock_guard<std::mutex> lock(g_quota_mutex);

    if (g_in_flight_requests.load() >= limit) {
        return false;
    }
    g_in_flight_requests.fetch_add(1);
    return true;
}

/** 释放并发配额 */
inline void release_request_quota() { g_in_flight_requests.fetch_sub(1); }

/** 并发配额守卫，保证任意返回路径都会释放 */
class RequestQuotaGuard {
public:
    /**
     * 构造配额守卫
     *
     * @param acquired 是否已成功占用配额
     */
    explicit RequestQuotaGuard(bool acquired) : acquired_(acquired) {}

    ~RequestQuotaGuard() {
        if (acquired_) {
            release_request_quota();
        }
    }

    RequestQuotaGuard(const RequestQuotaGuard &) = delete;
    RequestQuotaGuard &operator=(const RequestQuotaGuard &) = delete;

private:
    bool acquired_;
};

} // namespace atp_rpc

#endif /* ATP_ENGINE_GRPC_GUARD_RPC_QUOTA_H */
