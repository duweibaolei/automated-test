package com.dwl.dao.quality.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.quality.entity.LinkNodeQualityStat;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 链路节点质量统计 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "链路节点质量统计 Mapper 接口")
@Mapper
public interface LinkNodeQualityStatMapper extends BaseMapper<LinkNodeQualityStat> {

    /**
     * 按（link_node_id，report_id）幂等写入节点质量统计
     *
     * @param stat 节点质量统计
     * @return 受影响行数
     */
    @Insert("""
        INSERT INTO link_node_quality_stat (
            id, link_id, link_node_id, node_order, node_type, node_name, report_id, executed_cases,
            passed_cases, failed_cases, pass_rate, avg_duration_ms, stat_date, is_delete
        )
        VALUES (
            #{stat.id}, #{stat.linkId}, #{stat.linkNodeId}, #{stat.nodeOrder}, #{stat.nodeType},
            #{stat.nodeName}, #{stat.reportId}, #{stat.executedCases}, #{stat.passedCases},
            #{stat.failedCases}, #{stat.passRate}, #{stat.avgDurationMs}, #{stat.statDate}, 0
        ) ON DUPLICATE KEY
        UPDATE link_id = VALUES(link_id), node_order = VALUES(node_order), node_type = VALUES(node_type),
            node_name = VALUES(node_name), executed_cases = VALUES(executed_cases),
            passed_cases = VALUES(passed_cases), failed_cases = VALUES(failed_cases),
            pass_rate = VALUES(pass_rate), avg_duration_ms = VALUES(avg_duration_ms),
            stat_date = VALUES(stat_date), is_delete = 0, updated_at = NOW()
        """)
    int upsert(@Param("stat") LinkNodeQualityStat stat);
}
