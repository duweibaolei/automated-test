package com.dwl.service.execution.application.command.task;

import com.dwl.common.enums.execution.BrowserType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 更新测试任务命令
 * <p>
 * 仅更新传入的非空字段；scheduleCron 传空串表示清空 CRON 与下次触发时间；
 * 触发器来源与任务编号不可修改
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        更新测试任务命令
        
        仅更新传入的非空字段；scheduleCron 传空串表示清空 CRON 与下次触发时间；
        触发器来源与任务编号不可修改
        """)
public class UpdateTestTaskCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务 ID
     */
    @NotNull(message = "任务 ID 不能为空")
    @Schema(description = "任务 ID",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long taskId;

    /**
     * 任务名称，不传表示不修改
     */
    @Size(max = 256, message = "任务名称长度不能超过 256")
    @Schema(description = "任务名称，不传表示不修改",
            example = "登录模块回归测试")
    private String taskName;

    /**
     * 执行环境 ID，不传表示不修改
     */
    @Schema(description = "执行环境 ID，不传表示不修改")
    private Long envId;

    /**
     * 浏览器类型：chromium/firefox/webkit，不传表示不修改
     */
    @Schema(description = "浏览器类型：chromium/firefox/webkit，不传表示不修改",
            example = "chromium",
            implementation = BrowserType.class)
    private String browserType;

    /**
     * 并发数，不传表示不修改
     */
    @Schema(description = "并发数，不传表示不修改",
            example = "1")
    private Integer concurrency;

    /**
     * 失败重试次数，不传表示不修改
     */
    @Schema(description = "失败重试次数，不传表示不修改",
            example = "0")
    private Integer retryCount;

    /**
     * 定时 CRON 表达式：不传表示不修改，空串表示清空，合法表达式会立即重算下次触发时间
     */
    @Schema(description = "定时 CRON 表达式：不传表示不修改，空串表示清空，合法表达式会立即重算下次触发时间",
            example = "0 0 2 * * ?")
    private String scheduleCron;

    /**
     * 关联用例 ID 列表，不传表示不修改；传入时整体替换（重复 ID 会被去重）
     */
    @Schema(description = "关联用例 ID 列表，不传表示不修改；传入时整体替换（重复 ID 会被去重）")
    private List<Long> caseIds;
}
