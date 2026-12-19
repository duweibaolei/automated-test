package com.dwl.service.execution.application.command.lifecycle;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 启停测试任务命令
 * <p>
 * 停用的定时任务模板不再参与调度扫描，但保留配置与下次触发时间
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        启停测试任务命令
        
        停用的定时任务模板不再参与调度扫描，但保留配置与下次触发时间
        """)
public class ToggleTestTaskEnabledCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务 ID
     */
    @Schema(description = "任务 ID",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long taskId;

    /**
     * 目标状态：true 启用 false 停用
     */
    @Schema(description = "目标状态：true 启用 false 停用",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private boolean enabled;
}
