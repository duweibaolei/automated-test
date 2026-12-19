package com.dwl.model.domain.quality.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 变更用例质量统计实体
 * <p>
 * 质量报表域内按变更分析落库的用例粒度指标，保存用例通过率与缺陷数
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("change_case_quality_stat")
@Schema(description = """
        变更用例质量统计实体
        
        质量报表域内按变更分析落库的用例粒度指标，保存用例通过率与缺陷数
        """)
public class ChangeCaseQualityStat extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 变更分析 ID
     */
    @Schema(description = "变更分析 ID")
    private Long analysisId;

    /**
     * 用例 ID
     */
    @Schema(description = "用例 ID")
    private Long caseId;

    /**
     * 用例编号快照
     */
    @Schema(description = "用例编号快照")
    private String caseNo;

    /**
     * 用例名称快照
     */
    @Schema(description = "用例名称快照")
    private String caseName;

    /**
     * 触发统计的报告 ID
     */
    @Schema(description = "触发统计的报告 ID")
    private Long reportId;

    /**
     * 执行次数
     */
    @Schema(description = "执行次数")
    private Integer executionCount;

    /**
     * 通过次数
     */
    @Schema(description = "通过次数")
    private Integer passedCount;

    /**
     * 失败次数
     */
    @Schema(description = "失败次数")
    private Integer failedCount;

    /**
     * 用例通过率（%）
     */
    @Schema(description = "用例通过率（%）")
    private BigDecimal passRate;

    /**
     * 关联缺陷数
     */
    @Schema(description = "关联缺陷数")
    private Integer defectCount;

    /**
     * 统计日期
     */
    @Schema(description = "统计日期")
    private LocalDate statDate;

}
