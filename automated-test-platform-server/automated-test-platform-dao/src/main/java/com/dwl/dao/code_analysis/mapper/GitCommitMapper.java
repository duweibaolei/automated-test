package com.dwl.dao.code_analysis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.code_analysis.aggregate.GitCommit;
import org.apache.ibatis.annotations.Mapper;

/**
 * Git 提交记录 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
public interface GitCommitMapper extends BaseMapper<GitCommit> {
}