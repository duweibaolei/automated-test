/**
 * @file proto_mapper.h
 * gRPC 请求/响应与引擎结果结构映射接口
 * <p>
 * 收敛 diff、impact、branch 三个 RPC 的契约字段转换，服务实现只保留
 * 守卫编排与日志输出。ImpactRequestStorage 中的指针指向请求生命周期内的
 * 字符串与内部数组，必须在 RPC 调用期间保持有效。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_GRPC_MAPPING_PROTO_MAPPER_H
#define ATP_ENGINE_GRPC_MAPPING_PROTO_MAPPER_H

#include "code_analysis.grpc.pb.h"
#include "types/branch_types.h"
#include "types/diff_types.h"
#include "types/impact_types.h"

#include <vector>

/** gRPC 契约映射工具 */
namespace atp_proto {

/** 影响分析请求的 C 结构存储 */
struct ImpactRequestStorage {
    std::vector<ImpactChangedFile> entries;          /**< 变更文件视图数组 */
    std::vector<std::vector<int>> added_lines;       /**< 新增行号存储 */
    std::vector<std::vector<int>> removed_lines;     /**< 删除行号存储 */
};

/**
 * 把影响分析请求解包为 C 结构视图
 * <p>
 * changed_file_details 非空时优先使用并忽略 changed_files；否则只读取路径列表。
 * </p>
 *
 * @param request gRPC 影响分析请求
 * @param storage 输出存储（指针仅在本次请求内有效）
 */
void unpack_impact_request(const delta::engine::v1::ImpactRequest& request,
                           ImpactRequestStorage* storage);

/**
 * 填充差异计算结果响应
 *
 * @param result C 层差异结果
 * @param response gRPC 差异响应
 */
void fill_diff_response(const DiffResult& result,
                        delta::engine::v1::DiffResponse* response);

/**
 * 填充影响分析结果响应
 *
 * @param result C 层影响分析结果
 * @param response gRPC 影响分析响应
 */
void fill_impact_response(const ImpactResult& result,
                          delta::engine::v1::ImpactResponse* response);

/**
 * 填充分支枚举结果响应
 *
 * @param result C 层分支枚举结果
 * @param response gRPC 分支响应
 */
void fill_branch_response(const BranchListResult& result,
                          delta::engine::v1::ListBranchesResponse* response);

} // namespace atp_proto

#endif /* ATP_ENGINE_GRPC_MAPPING_PROTO_MAPPER_H */
