/**
 * @file rpc_observability.h
 * gRPC 结构化日志字段清洗与格式化
 * <p>
 * 只负责单行日志字段安全化与 RPC 完成日志拼接，不涉及中断状态构造。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_GRPC_GUARD_RPC_OBSERVABILITY_H
#define ATP_ENGINE_GRPC_GUARD_RPC_OBSERVABILITY_H

#include <grpcpp/grpcpp.h>

#include <algorithm>
#include <cstddef>
#include <string>

/** gRPC 请求守卫与可观测性工具 */
namespace atp_rpc {

/** 单个日志字段保留的最大字节数 */
constexpr std::size_t LOG_FIELD_MAX_BYTES = 64;

/** 空字段占位符 */
constexpr const char *EMPTY_FIELD = "-";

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

} // namespace atp_rpc

#endif /* ATP_ENGINE_GRPC_GUARD_RPC_OBSERVABILITY_H */
