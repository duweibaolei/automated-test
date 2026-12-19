package com.dwl.mq.execution.message;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.io.Serial;
import java.io.Serializable;

/**
 * 任务执行指令步骤消息
 * <p>
 * 跨语言契约：字段命名需与执行节点（Playwright）约定一致
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        任务执行指令步骤消息
        
        跨语言契约：字段命名需与执行节点（Playwright）约定一致
        """)
public class TaskExecuteStepMessage implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 步骤序号
     */
    @Schema(description = "步骤序号")
    private Integer stepOrder;

    /**
     * 元素 ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "元素 ID",
            type = "string")
    private Long elementId;

    /**
     * 动作类型
     */
    @Schema(description = "动作类型")
    private String actionType;

    /**
     * 动作入参
     */
    @Schema(description = "动作入参")
    private String actionValue;

    /**
     * 断言类型
     */
    @Schema(description = "断言类型")
    private String assertType;

    /**
     * 断言期望值
     */
    @Schema(description = "断言期望值")
    private String assertValue;

    /**
     * 等待超时（毫秒）
     */
    @Schema(description = "等待超时（毫秒）")
    private Integer waitTimeout;

    /**
     * 步骤描述
     */
    @Schema(description = "步骤描述")
    private String description;

    /**
     * 主定位类型
     */
    @Schema(description = "主定位类型")
    private String locatorType;

    /**
     * 主定位值
     */
    @Schema(description = "主定位值")
    private String locatorValue;

    /**
     * 备份定位类型
     */
    @Schema(description = "备份定位类型")
    private String backupLocatorType;

    /**
     * 备份定位值
     */
    @Schema(description = "备份定位值")
    private String backupLocatorValue;
}
