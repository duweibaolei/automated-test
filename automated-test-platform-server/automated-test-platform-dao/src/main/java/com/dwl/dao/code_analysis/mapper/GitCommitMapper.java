package com.dwl.dao.code_analysis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.code_analysis.aggregate.GitCommit;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;

/**
 * Git 提交记录 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "Git 提交记录 Mapper 接口")
@Mapper
public interface GitCommitMapper extends BaseMapper<GitCommit> {
}
