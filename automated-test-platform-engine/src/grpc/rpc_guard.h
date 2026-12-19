/**
 * @file rpc_guard.h
 * gRPC 请求守卫与可观测性工具
 * <p>
 * 收敛并发配额、取消/截止时间轮询、中断原因映射与结构化完成日志格式，
 * 供 code_analysis_service.cpp 与定向测试共用，不包含业务字段映射。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_RPC_GUARD_H
#define ATP_ENGINE_RPC_GUARD_H

#include "common/engine_status.h"
#include "common/engine_messages.h"
#include "types/cancel_types.h"

#include <grpcpp/grpcpp.h>

#include <algorithm>
#include <atomic>
#include <chrono>
#include <cstddef>
#include <cstdlib>
#include <mutex>
#include <string>
#include <thread>

/** gRPC 请求守卫与可观测性工具 */
namespace atp_rpc {

/** 默认 RPC 截止时间（毫秒） */
constexpr long long DEFAULT_RPC_TIMEOUT_MS = 120000;

/** 默认并发 RPC 上限 */
constexpr int DEFAULT_MAX_CONCURRENT_REQUESTS = 4;

/** 取消轮询间隔（毫秒） */
constexpr int CANCEL_POLL_INTERVAL_MS = 100;

/** 单个日志字段保留的最大字节数 */
constexpr std::size_t LOG_FIELD_MAX_BYTES = 64;

/** 空字段占位符 */
constexpr const char *EMPTY_FIELD = "-";

/**
 * 读取环境变量中的整数配置
 *
 * @param name 变量名
 * @param fallback 默认值
 * @return 配置值，未设置或非正数时返回默认值
 */
inline long long read_env_integer(const char *name, long long fallback) {
    const char *value = std::getenv(name);

    if (value == nullptr || value[0] == '\0') {
        return fallback;
    }
    const long long parsed = std::atoll(value);
    return parsed > 0 ? parsed : fallback;
}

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
    const auto limit = static_cast<int>(
        read_env_integer("ENGINE_MAX_CONCURRENT_REQUESTS", DEFAULT_MAX_CONCURRENT_REQUESTS));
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

/**
 * 请求取消与截止时间守卫
 * <p>
 * 轮询 ServerContext 的取消状态并执行服务端截止时间，向 C 层提供取消回调。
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
          timeout_ms_(read_env_integer("ENGINE_RPC_TIMEOUT_MS", DEFAULT_RPC_TIMEOUT_MS)),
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

/** RPC 中断判定结果 */
struct RpcInterruption {
    bool interrupted;           /**< 是否应放弃结果并中断 RPC */
    int log_code;               /**< 结构化日志中的结果码 */
    grpc::StatusCode grpc_code; /**< 返回给客户端的 gRPC 状态码 */
    const char *reason;         /**< 中断原因，未中断时为空串 */
};

/**
 * 把取消或超时映射为 499 处理分支
 * <p>
 * C 层已返回 499 或取消守卫已置位时统一进入中断分支：日志码固定为 499，
 * gRPC 状态按原因区分为 CANCELLED（客户端取消或关闭）与
 * DEADLINE_EXCEEDED（服务端截止时间到达）。
 * </p>
 *
 * @param result_code C 层结果码
 * @param cancelled 取消守卫是否已置位
 * @param timed_out 是否由服务端截止时间触发
 * @return 中断判定结果
 */
inline RpcInterruption resolve_rpc_interruption(int result_code, bool cancelled, bool timed_out) {
    if (result_code != ENGINE_REQUEST_CANCELLED && !cancelled) {
        return RpcInterruption{false, result_code, grpc::StatusCode::OK, ""};
    }
    return RpcInterruption{
        true,
        ENGINE_REQUEST_CANCELLED,
        timed_out ? grpc::StatusCode::DEADLINE_EXCEEDED : grpc::StatusCode::CANCELLED,
        timed_out ? ATP_ENGINE_MSG_TIMEOUT_INTERRUPTED : ATP_ENGINE_MSG_REQUEST_CANCELLED};
}

/**
 * 清洗单个日志字段
 * <p>
 * 控制字符与空白替换为下划线，超长内容按 UTF-8 字符边界截断，空值输出占位符，
 * 避免请求方传入的 trace_id 破坏单行日志或 gRPC 状态消息。
 * </p>
 *
 * @param value 原始字段值
 * @return 可安全写入日志与状态消息的字段值
 */
inline std::string sanitize_log_field(const std::string &value) {
    if (value.empty()) {
        return EMPTY_FIELD;
    }
    std::size_t limit = std::min(value.size(), LOG_FIELD_MAX_BYTES);

    // 截断点落在多字节字符中间时扩展到该字符结束，保证输出仍是合法 UTF-8
    while (limit < value.size() && (static_cast<unsigned char>(value[limit]) & 0xC0) == 0x80) {
        ++limit;
    }

    std::string sanitized;

    sanitized.reserve(limit);
    for (std::size_t index = 0; index < limit; ++index) {
        const unsigned char byte = static_cast<unsigned char>(value[index]);

        if (byte < 0x20 || byte == 0x7F || byte == ' ') {
            sanitized.push_back('_');
        } else {
            sanitized.push_back(value[index]);
        }
    }
    return sanitized.empty() ? EMPTY_FIELD : sanitized;
}

/**
 * 格式化一行 RPC 完成日志
 * <p>
 * 只记录可定位请求的字段与结果，不记录仓库地址与凭证，traceId 由请求回显。
 * </p>
 *
 * @param rpc RPC 名称
 * @param trace_id 请求携带的链路追踪标识
 * @param repo_id 仓库 ID
 * @param branch 分支
 * @param revision 目标修订
 * @param elapsed_ms 已耗时毫秒
 * @param code 结果码
 * @param item_count 产出条目数
 * @param cancelled 是否已取消
 * @param timed_out 是否因服务端截止时间中断
 * @param status gRPC 状态
 * @return 单行结构化日志内容
 */
inline std::string format_rpc_log_line(const char *rpc, const std::string &trace_id,
                                       long long repo_id, const std::string &branch,
                                       const std::string &revision, long long elapsed_ms,
                                       int code, int item_count, bool cancelled, bool timed_out,
                                       const grpc::Status &status) {
    std::string line = "[rpc] name=";

    line += (rpc != nullptr && rpc[0] != '\0') ? rpc : EMPTY_FIELD;
    line += " traceId=";
    line += sanitize_log_field(trace_id);
    line += " repoId=";
    line += std::to_string(repo_id);
    line += " branch=";
    line += sanitize_log_field(branch);
    line += " revision=";
    line += sanitize_log_field(revision);
    line += " elapsedMs=";
    line += std::to_string(elapsed_ms);
    line += " code=";
    line += std::to_string(code);
    line += " items=";
    line += std::to_string(item_count);
    line += " cancelled=";
    line += cancelled ? "1" : "0";
    line += " timedOut=";
    line += timed_out ? "1" : "0";
    line += " grpcStatus=";
    line += std::to_string(static_cast<int>(status.error_code()));
    return line;
}

/**
 * 生成中断状态并回显 traceId
 *
 * @param interruption 中断判定结果
 * @param trace_id 请求携带的链路追踪标识
 * @return 带 traceId 的 gRPC 状态
 */
inline grpc::Status make_interruption_status(const RpcInterruption &interruption,
                                            const std::string &trace_id) {
    const std::string trace_field = sanitize_log_field(trace_id);
    std::string message =
        interruption.reason != nullptr ? interruption.reason : ATP_ENGINE_MSG_REQUEST_CANCELLED;

    if (trace_field != EMPTY_FIELD) {
        message += "（traceId=";
        message += trace_field;
        message += "）";
    }
    return grpc::Status(interruption.grpc_code, message);
}

} // namespace atp_rpc

#endif /* ATP_ENGINE_RPC_GUARD_H */
