package com.dwl.dao.test_management.mapper.testcase.version;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.test_management.entity.CaseVersion;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用例版本历史 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "用例版本历史 Mapper 接口")
@Mapper
public interface CaseVersionMapper extends BaseMapper<CaseVersion> {
}
