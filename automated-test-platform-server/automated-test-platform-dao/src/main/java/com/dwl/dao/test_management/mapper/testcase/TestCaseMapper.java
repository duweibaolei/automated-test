package com.dwl.dao.test_management.mapper.testcase;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 测试用例 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "测试用例 Mapper 接口")
@Mapper
public interface TestCaseMapper extends BaseMapper<TestCase> {

    /**
     * 查询指定前缀下最大的用例编号流水号
     * <p>
     * 原生 SQL 不过滤 is_delete：逻辑删除的编号仍占用唯一键，必须参与最大值计算。
     *
     * @param prefix 用例编号前缀，如 TC-
     * @return 最大流水号，无记录返回 null
     */
    @Select("""
        SELECT MAX(CAST (SUBSTRING(case_no, LENGTH(#{prefix}) + 1) AS UNSIGNED))
        FROM test_case
        WHERE case_no LIKE CONCAT(#{prefix}, '%')
        """)
    Long selectMaxCaseNoNumber(@Param("prefix") String prefix);
}
