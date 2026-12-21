package com.dwl.dao.test_management.mapper.tag;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.test_management.aggregate.CaseTag;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用例标签 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
public interface CaseTagMapper extends BaseMapper<CaseTag> {
}