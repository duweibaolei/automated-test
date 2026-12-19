package com.dwl.dao.system.mapper.gitrepository;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.system.aggregate.RepositoryBranch;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = """
        Git 仓库分支缓存 Mapper 接口
        
        缓存整批替换需要物理删除旧行，逻辑删除会与 uk_repo_branch 唯一键冲突。
        """)
public interface RepositoryBranchMapper extends BaseMapper<RepositoryBranch> {

    /**
     * 物理删除仓库的全部分支缓存行
     *
     * @param repositoryId 仓库 ID
     * @return 删除行数
     */
    @Delete("""
        DELETE FROM sys_repository_branch
        WHERE repository_id = #{repositoryId}
        """)
    int deleteByRepositoryIdPhysically(@Param("repositoryId") Long repositoryId);

}
