package com.dwl.dao.system.mapper.gitrepository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.system.aggregate.RepositoryBranch;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * Git 仓库分支缓存 Mapper 接口
 * <p>
 * 缓存整批替换需要物理删除旧行，逻辑删除会与 uk_repo_branch 唯一键冲突。
 *
 * @Author ByDWL
 */
@Mapper
public interface RepositoryBranchMapper extends BaseMapper<RepositoryBranch> {

    /**
     * 物理删除仓库的全部分支缓存行
     *
     * @param repositoryId 仓库 ID
     */
    @Delete("""
        DELETE FROM sys_repository_branch
        WHERE repository_id = #{repositoryId}
        """)
    void deleteByRepositoryIdPhysically(@Param("repositoryId") Long repositoryId);

}