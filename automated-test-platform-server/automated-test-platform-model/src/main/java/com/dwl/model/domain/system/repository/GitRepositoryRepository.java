package com.dwl.model.domain.system.repository;


import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.system.aggregate.GitRepository;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Git 仓库配置仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层 GitRepositoryRepositoryImpl，仓储只操作聚合根，封装 Git 仓库配置的持久化与检索细节。
 *
 * @Author ByDWL
 */
@Schema(description = """
        Git 仓库配置仓储接口
        
        定义在领域层，实现在基础设施层 GitRepositoryRepositoryImpl，仓储只操作聚合根，封装 Git 仓库配置的持久化与检索细节。
        """)
public interface GitRepositoryRepository extends Repository<GitRepository, Long> {

    /**
     * 查询全部已启用的 Git 仓库
     * <p>
     * 轮询调度器每轮扫描的输入集合，已禁用仓库不在列表中
     *
     * @return 启用中的 Git 仓库列表
     */
    List<GitRepository> findAllEnabled();
}
