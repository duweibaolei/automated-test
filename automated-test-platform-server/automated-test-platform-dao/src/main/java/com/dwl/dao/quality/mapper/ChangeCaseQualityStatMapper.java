package com.dwl.dao.quality.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.quality.entity.ChangeCaseQualityStat;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 变更用例质量统计 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "变更用例质量统计 Mapper 接口")
@Mapper
public interface ChangeCaseQualityStatMapper extends BaseMapper<ChangeCaseQualityStat> {

    /**
     * 按（analysis_id，case_id）幂等写入用例质量统计
     *
     * @param stat 用例质量统计
     * @return 受影响行数
     */
    @Insert("""
        INSERT INTO change_case_quality_stat (
            id, analysis_id, case_id, case_no, case_name, report_id, execution_count, passed_count,
            failed_count, pass_rate, defect_count, stat_date, is_delete
        )
        VALUES (
            #{stat.id}, #{stat.analysisId}, #{stat.caseId}, #{stat.caseNo}, #{stat.caseName},
            #{stat.reportId}, #{stat.executionCount}, #{stat.passedCount}, #{stat.failedCount},
            #{stat.passRate}, #{stat.defectCount}, #{stat.statDate}, 0
        ) ON DUPLICATE KEY
        UPDATE case_no = VALUES(case_no), case_name = VALUES(case_name), report_id = VALUES(report_id),
            execution_count = VALUES(execution_count), passed_count = VALUES(passed_count),
            failed_count = VALUES(failed_count), pass_rate = VALUES(pass_rate),
            defect_count = VALUES(defect_count), stat_date = VALUES(stat_date), is_delete = 0,
            updated_at = NOW()
        """)
    int upsert(@Param("stat") ChangeCaseQualityStat stat);
}
