package com.dwl.service.code_analysis.application.query;

import com.dwl.common.query.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 受影响用例分页查询
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Schema(description = "受影响用例分页查询")
public class AffectedCasePageQuery extends PageQuery {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 分析 ID
     */
    @Schema(description = "分析 ID",
            example = "1")
    private Long analysisId;

    /**
     * 影响类型：added/modified/deleted/risk_affected
     */
    @Schema(description = "影响类型：added/modified/deleted/risk_affected",
            example = "modified")
    private String affectedType;

    /**
     * 处理状态：pending/tested/bypassed
     */
    @Schema(description = "处理状态：pending/tested/bypassed",
            example = "pending")
    private String handlingStatus;

    /**
     * 用例编号或名称关键字
     */
    @Schema(description = "用例编号或名称关键字",
            example = "登录")
    private String keyword;
}
