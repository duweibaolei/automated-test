package com.dwl.model.domain.quality.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 报告与执行结果关联实体
 * <p>
 * TestReport 聚合内的实体，记录测试报告与执行结果的关联关系
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("report_execution_relation")
@Schema(description = """
        报告与执行结果关联实体
        
        TestReport 聚合内的实体，记录测试报告与执行结果的关联关系
        """)
public class ReportExecutionRelation extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 报告 ID
     */
    @Schema(description = "报告 ID")
    private Long reportId;

    /**
     * 执行记录 ID
     */
    @Schema(description = "执行记录 ID")
    private Long executionId;

    /**
     * 工厂方法：创建报告与执行关联
     *
     * @param reportId    报告 ID
     * @param executionId 执行记录 ID
     * @return 新关联
     */
    public static ReportExecutionRelation create(Long reportId, Long executionId) {
        return ReportExecutionRelation.builder()
                .reportId(reportId)
                .executionId(executionId)
                .build();
    }

}
