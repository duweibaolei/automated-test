package com.dwl.dao.system.mapper.gitrepository;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.system.aggregate.GitRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;

/**
 * Git 仓库配置 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
@Schema(description = "Git 仓库配置 Mapper 接口")
public interface GitRepositoryMapper extends BaseMapper<GitRepository> {
}
