package com.dwl.service.quality.application.command;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 发布报告命令
 * <p>
 * 将草稿报告发布为已发布状态；报告 ID 由接口路径回填
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        发布报告命令
        
        将草稿报告发布为已发布状态；报告 ID 由接口路径回填
        """)
public class PublishReportCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 报告 ID
     */
    @Schema(description = "报告 ID")
    private Long reportId;
}
