package com.dwl.dao.test_management.mapper.testcase.step;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.test_management.entity.CaseStep;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用例步骤 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "用例步骤 Mapper 接口")
@Mapper
public interface CaseStepMapper extends BaseMapper<CaseStep> {
}
