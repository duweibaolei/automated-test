package com.dwl.dao.test_management.mapper.testcase.analysis;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.test_management.entity.CaseAnalysisRelation;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用例与分析关联 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "用例与分析关联 Mapper 接口")
@Mapper
public interface CaseAnalysisRelationMapper extends BaseMapper<CaseAnalysisRelation> {

    /**
     * 幂等插入一条用例关联
     * <p>
     * 并发重复投递撞 uk_case_analysis 唯一键时 INSERT IGNORE 静默跳过（返回 0），
     * 不抛唯一键异常，调用方无需在事务内捕获数据访问异常
     *
     * @param relation 关联实体，ID 必须由调用方预先分配
     * @return 实际插入行数，唯一键冲突返回 0
     */
    @Insert("INSERT IGNORE " +
            "INTO case_analysis_relation ( " +
            "    id, case_id, analysis_id, affected_type, handling_status, is_delete, created_at, updated_at " +
            ") " +
            "VALUES (#{id}, #{caseId}, #{analysisId}, #{affectedType}, #{handlingStatus}, 0, NOW(), NOW())")
    int insertIgnore(CaseAnalysisRelation relation);
}
