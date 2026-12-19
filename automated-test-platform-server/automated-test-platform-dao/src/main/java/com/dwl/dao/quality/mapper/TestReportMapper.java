package com.dwl.dao.quality.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.quality.aggregate.TestReport;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 测试报告 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "测试报告 Mapper 接口")
@Mapper
public interface TestReportMapper extends BaseMapper<TestReport> {

    /**
     * 查询指定前缀下最大的报告编号流水号
     *
     * @param prefix 报告编号前缀，如 RPT-20261116-
     * @return 最大流水号，无记录返回 null
     */
    @Select("""
        SELECT MAX(CAST (SUBSTRING(report_no, LENGTH(#{prefix}) + 1) AS UNSIGNED))
        FROM test_report
        WHERE report_no LIKE CONCAT(#{prefix}, '%')
        """)
    Long selectMaxReportNoNumber(@Param("prefix") String prefix);
}
