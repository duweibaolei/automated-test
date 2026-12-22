/**
 * @file rpc_interruption.h
 * gRPC 取消/超时中断原因映射与状态构造
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_GRPC_GUARD_RPC_INTERRUPTION_H
#define ATP_ENGINE_GRPC_GUARD_RPC_INTERRUPTION_H

#include "common/engine_messages.h"
#include "common/engine_status.h"
#include "grpc/guard/rpc_observability.h"

#include <grpcpp/grpcpp.h>

#include <string>

/** gRPC 请求守卫与可观测性工具 */
namespace atp_rpc {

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

#endif /* ATP_ENGINE_GRPC_GUARD_RPC_INTERRUPTION_H */
