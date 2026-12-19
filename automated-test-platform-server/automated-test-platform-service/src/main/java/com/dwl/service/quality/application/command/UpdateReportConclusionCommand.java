package com.dwl.service.quality.application.command;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 更新报告手动结论命令
 * <p>
 * 仅更新人工结论与备注，不改变报告统计字段与状态；报告 ID 由接口路径回填
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        更新报告手动结论命令
        
        仅更新人工结论与备注，不改变报告统计字段与状态；报告 ID 由接口路径回填
        """)
public class UpdateReportConclusionCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 报告 ID
     */
    @Schema(description = "报告 ID")
    private Long reportId;

    /**
     * 手动结论
     */
    @Size(max = 2000, message = "手动结论长度不能超过 2000")
    @Schema(description = "手动结论",
            example = "核心链路通过，遗留两项非阻塞问题")
    private String conclusion;

    /**
     * 备注
     */
    @Size(max = 2000, message = "备注长度不能超过 2000")
    @Schema(description = "备注",
            example = "待下一迭代回归")
    private String remark;
}
