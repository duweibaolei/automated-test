package com.dwl.service.quality.application.vo;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.quality.aggregate.TestReport;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 测试报告视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = TestReport.class, includeSuperclass = false,
        exclude = {"executionId", "passCount", "failCount", "skipCount"})
@Schema(description = "测试报告视图对象")
public class TestReportVO extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 报告 ID
     */
    @Schema(description = "报告 ID")
    private Long id;

    /**
     * 任务名称
     */
    @Schema(description = "任务名称")
    private String taskName;

    /**
     * 通过数
     */
    @Schema(description = "通过数")
    private Integer passedCount;

    /**
     * 失败数
     */
    @Schema(description = "失败数")
    private Integer failedCount;

    /**
     * 跳过数
     */
    @Schema(description = "跳过数")
    private Integer skippedCount;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
