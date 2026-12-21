package com.dwl.dao.system.mapper.gitrepository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.system.aggregate.GitRepository;
import org.apache.ibatis.annotations.Mapper;

/**
 * Git 仓库配置 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
public interface GitRepositoryMapper extends BaseMapper<GitRepository> {
}