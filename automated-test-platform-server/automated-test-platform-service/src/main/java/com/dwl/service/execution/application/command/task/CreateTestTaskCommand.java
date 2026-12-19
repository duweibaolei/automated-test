package com.dwl.service.execution.application.command.task;

import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.execution.BrowserType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 创建测试任务命令
 * <p>
 * 任务编号由后端生成，命令中不包含 taskNo；创建不触发执行
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        创建测试任务命令
        
        任务编号由后端生成，命令中不包含 taskNo；创建不触发执行
        """)
public class CreateTestTaskCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务名称
     */
    @NotBlank(message = "任务名称不能为空")
    @Size(max = 256, message = "任务名称长度不能超过 256")
    @Schema(description = "任务名称",
            example = "登录模块回归测试",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String taskName;

    /**
     * 触发来源：auto/manual/scheduled (默认 manual)
     */
    @Schema(description = "触发来源：auto/manual/scheduled (默认 manual)",
            example = "manual",
            implementation = SourceType.class)
    private String triggerSource;

    /**
     * 关联变更分析 ID (自动触发时)
     */
    @Schema(description = "关联变更分析 ID (自动触发时)")
    private Long analysisId;

    /**
     * 执行环境 ID
     */
    @Schema(description = "执行环境 ID")
    private Long envId;

    /**
     * 浏览器类型：chromium/firefox/webkit (默认 chromium)
     */
    @Schema(description = "浏览器类型：chromium/firefox/webkit (默认 chromium)",
            example = "chromium",
            implementation = BrowserType.class)
    private String browserType;

    /**
     * 并发数 (默认 1)
     */
    @Schema(description = "并发数 (默认 1)",
            example = "1")
    private Integer concurrency;

    /**
     * 失败重试次数 (默认 0)
     */
    @Schema(description = "失败重试次数 (默认 0)",
            example = "0")
    private Integer retryCount;

    /**
     * 定时 CRON 表达式 (定时来源时写入)
     */
    @Schema(description = "定时 CRON 表达式 (定时来源时写入)")
    private String scheduleCron;

    /**
     * 关联用例 ID 列表 (重复 ID 会被去重)
     */
    @NotEmpty(message = "任务必须关联至少一条用例")
    @Schema(description = "关联用例 ID 列表 (重复 ID 会被去重)",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> caseIds;
}
