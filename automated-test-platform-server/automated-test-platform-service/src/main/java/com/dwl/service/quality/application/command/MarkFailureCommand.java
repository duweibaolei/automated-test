package com.dwl.service.quality.application.command;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 手动标记失败原因命令
 * <p>
 * 对报告中的一条失败执行记录标记真实失败原因；同一执行记录重复标记时覆盖原标记
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        手动标记失败原因命令
        
        对报告中的一条失败执行记录标记真实失败原因；同一执行记录重复标记时覆盖原标记
        """)
public class MarkFailureCommand implements Serializable {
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
     * 失败原因：bug/flaky/env
     */
    @Schema(description = "失败原因：bug/flaky/env")
    @NotBlank(message = "失败原因不能为空")
    private String failureReason;

    /**
     * 补充说明
     */
    @Schema(description = "补充说明")
    private String description;
}
