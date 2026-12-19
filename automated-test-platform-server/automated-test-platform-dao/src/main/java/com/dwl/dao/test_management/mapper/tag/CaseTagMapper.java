package com.dwl.dao.test_management.mapper.tag;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.test_management.aggregate.CaseTag;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用例标签 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "用例标签 Mapper 接口")
@Mapper
public interface CaseTagMapper extends BaseMapper<CaseTag> {
}
