package com.dwl.service.quality.application.query;

import com.dwl.common.query.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 测试报告分页查询
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Schema(description = "测试报告分页查询")
public class ReportPageQuery extends PageQuery {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务 ID，用于任务中心按任务查看报告
     */
    @Schema(description = "任务 ID，用于任务中心按任务查看报告")
    private Long taskId;

    /**
     * 报告编号关键字
     */
    @Schema(description = "报告编号关键字")
    private String keyword;

    /**
     * 报告类型：task/link/change
     */
    @Schema(description = "报告类型：task/link/change")
    private String reportType;

    /**
     * 报告状态：draft/published
     */
    @Schema(description = "报告状态：draft/published")
    private String status;
}
