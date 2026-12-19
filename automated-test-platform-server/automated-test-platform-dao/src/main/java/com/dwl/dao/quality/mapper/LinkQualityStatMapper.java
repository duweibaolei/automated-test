package com.dwl.dao.quality.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.quality.entity.LinkQualityStat;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 链路质量统计 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "链路质量统计 Mapper 接口")
@Mapper
public interface LinkQualityStatMapper extends BaseMapper<LinkQualityStat> {

    /**
     * 按（link_id，report_id）幂等写入链路质量统计
     *
     * @param stat 链路质量统计
     * @return 受影响行数
     */
    @Insert("""
        INSERT INTO link_quality_stat (
            id, link_id, link_no, link_name, report_id, task_id, executed_cases, failed_cases, pass_rate,
            avg_duration_ms, stat_date, is_delete
        )
        VALUES (
            #{stat.id}, #{stat.linkId}, #{stat.linkNo}, #{stat.linkName}, #{stat.reportId}, #{stat.taskId},
            #{stat.executedCases}, #{stat.failedCases}, #{stat.passRate}, #{stat.avgDurationMs},
            #{stat.statDate}, 0
        ) ON DUPLICATE KEY
        UPDATE link_no = VALUES(link_no), link_name = VALUES(link_name), task_id = VALUES(task_id),
            executed_cases = VALUES(executed_cases), failed_cases = VALUES(failed_cases),
            pass_rate = VALUES(pass_rate), avg_duration_ms = VALUES(avg_duration_ms),
            stat_date = VALUES(stat_date), is_delete = 0, updated_at = NOW()
        """)
    int upsert(@Param("stat") LinkQualityStat stat);
}
