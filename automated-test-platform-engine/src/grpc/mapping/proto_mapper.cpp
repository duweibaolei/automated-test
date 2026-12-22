/**
 * @file proto_mapper.cpp
 * gRPC 请求/响应与引擎结果结构映射实现
 *
 * @Author ByDWL
 */

#include "grpc/mapping/proto_mapper.h"

#include <string>

namespace atp_proto {

namespace {

/**
 * 解包 changed_file_details（带头号行号列表）
 *
 * @param request gRPC 影响分析请求
 * @param storage 输出存储
 */
void unpack_changed_details(const delta::engine::v1::ImpactRequest& request,
                            ImpactRequestStorage* storage) {
    const int count = request.changed_file_details_size();

    storage->entries.reserve(static_cast<size_t>(count));
    storage->added_lines.resize(static_cast<size_t>(count));
    storage->removed_lines.resize(static_cast<size_t>(count));
    for (int index = 0; index < count; ++index) {
        const auto& file = request.changed_file_details(index);
        const size_t slot = static_cast<size_t>(index);
        ImpactChangedFile entry;

        storage->added_lines[slot].assign(file.added_lines().begin(),
                                         file.added_lines().end());
        storage->removed_lines[slot].assign(file.removed_lines().begin(),
                                           file.removed_lines().end());
        entry.file_path = file.file_path().c_str();
        entry.added_lines = storage->added_lines[slot].data();
        entry.added_line_count =
            static_cast<int>(storage->added_lines[slot].size());
        entry.removed_lines = storage->removed_lines[slot].data();
        entry.removed_line_count =
            static_cast<int>(storage->removed_lines[slot].size());
        storage->entries.push_back(entry);
    }
}

/**
 * 解包 changed_files（仅路径列表）
 *
 * @param request gRPC 影响分析请求
 * @param storage 输出存储
 */
void unpack_changed_names(const delta::engine::v1::ImpactRequest& request,
                          ImpactRequestStorage* storage) {
    storage->entries.reserve(static_cast<size_t>(request.changed_files_size()));
    for (const auto& file : request.changed_files()) {
        ImpactChangedFile entry;

        entry.file_path = file.c_str();
        entry.added_lines = nullptr;
        entry.added_line_count = 0;
        entry.removed_lines = nullptr;
        entry.removed_line_count = 0;
        storage->entries.push_back(entry);
    }
}

/**
 * 填充单个文件差异
 *
 * @param source C 层文件差异
 * @param target proto 文件差异
 */
void fill_file_diff(const ::FileDiff& source, delta::engine::v1::FileDiff* target) {
    target->set_file_path(source.file_path != nullptr ? source.file_path : "");
    target->set_change_type(source.change_type != nullptr ? source.change_type : "");
    target->set_additions(source.additions);
    target->set_deletions(source.deletions);
    // 按实际长度拷贝补丁，避免依赖补丁内部的 NUL 终止
    if (source.patch != nullptr && source.patch_length > 0) {
        target->set_patch(std::string(source.patch,
                                      static_cast<size_t>(source.patch_length)));
    }
    target->set_patch_truncated(source.patch_truncated != 0);
    for (int line = 0; line < source.changed_line_count; ++line) {
        target->add_changed_lines(source.changed_lines[line]);
    }
    for (int line = 0; line < source.added_line_count; ++line) {
        target->add_added_lines(source.added_lines[line]);
    }
    for (int line = 0; line < source.removed_line_count; ++line) {
        target->add_removed_lines(source.removed_lines[line]);
    }
}

/**
 * 填充单个范围影响条目
 *
 * @param source C 层范围影响
 * @param target proto 范围影响
 */
void fill_scope_impact(const ::ScopeImpact& source,
                       delta::engine::v1::ScopeImpact* target) {
    target->set_scope_type(source.scope_type != nullptr ? source.scope_type : "");
    target->set_scope_name(source.scope_name != nullptr ? source.scope_name : "");
    target->set_scope_path(source.scope_path != nullptr ? source.scope_path : "");
    target->set_impact_kind(source.impact_kind != nullptr ? source.impact_kind : "");
    target->set_evidence(source.evidence != nullptr ? source.evidence : "");
    for (int file = 0; file < source.related_file_count; ++file) {
        target->add_related_files(
            source.related_files[file] != nullptr ? source.related_files[file] : "");
    }
}

} // namespace

void unpack_impact_request(const delta::engine::v1::ImpactRequest& request,
                           ImpactRequestStorage* storage) {
    if (storage == nullptr) {
        return;
    }
    storage->entries.clear();
    storage->added_lines.clear();
    storage->removed_lines.clear();
    if (request.changed_file_details_size() > 0) {
        unpack_changed_details(request, storage);
    } else {
        unpack_changed_names(request, storage);
    }
}

void fill_diff_response(const DiffResult& result,
                        delta::engine::v1::DiffResponse* response) {
    if (response == nullptr) {
        return;
    }
    response->set_code(result.code);
    response->set_message(result.message != nullptr ? result.message : "");
    response->set_patch_truncated(result.patch_truncated != 0);
    for (int index = 0; index < result.file_diff_count; ++index) {
        fill_file_diff(result.file_diffs[index], response->add_file_diffs());
    }
}

void fill_impact_response(const ImpactResult& result,
                          delta::engine::v1::ImpactResponse* response) {
    if (response == nullptr) {
        return;
    }
    response->set_code(result.code);
    response->set_message(result.message != nullptr ? result.message : "");
    for (int index = 0; index < result.impact_count; ++index) {
        fill_scope_impact(result.impacts[index], response->add_impacts());
    }
}

void fill_branch_response(const BranchListResult& result,
                          delta::engine::v1::ListBranchesResponse* response) {
    if (response == nullptr) {
        return;
    }
    response->set_code(result.code);
    response->set_message(result.message != nullptr ? result.message : "");
    for (int index = 0; index < result.branch_count; ++index) {
        const ::BranchInfo& source = result.branches[index];
        delta::engine::v1::BranchInfo* target = response->add_branches();

        target->set_name(source.name != nullptr ? source.name : "");
        target->set_is_default(source.is_default != 0);
    }
}

} // namespace atp_proto
