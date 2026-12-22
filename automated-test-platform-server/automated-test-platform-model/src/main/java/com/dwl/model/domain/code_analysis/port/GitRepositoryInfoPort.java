package com.dwl.model.domain.code_analysis.port;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 仓库配置查询端口
 * <p>
 * 代码分析域的出站端口，由系统管理域的防腐层实现。
 * 分析域只依赖本接口，不感知系统管理域的聚合根、仓储与表结构
 *
 * @Author ByDWL
 */
@Schema(description = """
        仓库配置查询端口
        
        代码分析域的出站端口，由系统管理域的防腐层实现。
        分析域只依赖本接口，不感知系统管理域的聚合根、仓储与表结构
        """)
public interface GitRepositoryInfoPort {

    /**
     * 查询仓库配置信息
     *
     * @param repoId 仓库 ID
     * @return 仓库信息，仓库不存在时为空
     */
    Optional<GitRepositoryInfo> findRepoInfo(Long repoId);

    /**
     * 查询全部已启用仓库配置信息
     * <p>
     * 供代码分析域轮询调度等批量任务使用；密钥字段仅随调用参数传递，禁止记录日志
     *
     * @return 已启用仓库信息列表，按创建时间倒序
     */
    List<GitRepositoryInfo> findEnabledRepoInfos();

    /**
     * 批量查询仓库名称
     * <p>
     * 列表场景按页内仓库 ID 批量取名称，避免逐条回查
     *
     * @param repoIds 仓库 ID 集合
     * @return 仓库 ID 到仓库名称的映射，缺失的仓库不出现在结果中
     */
    Map<Long, String> findRepoNames(Collection<Long> repoIds);

    /**
     * 查询仓库分支缓存
     * <p>
     * 分析侧分支下拉优先读缓存；缓存为空时调用方可回退到提交派生分支
     *
     * @param repoId 仓库 ID
     * @return 分支缓存快照，无缓存时为空
     */
    Optional<GitRepositoryBranchInfo> findBranchInfo(Long repoId);
}