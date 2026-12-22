package com.dwl.mq.execution.message;

import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.execution.port.context.ExecutableStep;
import com.dwl.model.domain.execution.port.result.ExecutionVariable;
import com.dwl.model.domain.execution.port.task.TaskExecutionCommand;
import com.dwl.model.domain.test_management.port.login.TestLoginConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 任务执行指令消息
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
        任务执行指令消息
        
        跨语言契约：字段命名需与执行节点（Playwright）约定一致
        """)
public class TaskExecuteMessage implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    // 雪花 ID 超出 JS Number 精度，必须以字符串下发，否则执行节点回传的 ID 会失真
    /**
     * 任务 ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "任务 ID",
            type = "string")
    private Long taskId;

    /**
     * 执行记录 ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "执行记录 ID",
            type = "string")
    private Long executionId;

    /**
     * 用例 ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "用例 ID",
            type = "string")
    private Long caseId;

    /**
     * 用例编号
     */
    @Schema(description = "用例编号")
    private String caseNo;

    /**
     * 用例名称
     */
    @Schema(description = "用例名称")
    private String caseName;

    /**
     * 执行环境 ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "执行环境 ID",
            type = "string")
    private Long envId;

    /**
     * 浏览器类型
     */
    @Schema(description = "浏览器类型")
    private String browserType;

    /**
     * 重试序号
     */
    @Schema(description = "重试序号")
    private Integer retryIndex;

    /**
     * 执行步骤
     */
    @Schema(description = "执行步骤")
    private List<TaskExecuteStepMessage> steps;

    /**
     * 消息契约版本
     */
    @Schema(description = "消息契约版本")
    private Integer schemaVersion;

    /**
     * 环境编码
     */
    @Schema(description = "环境编码")
    private String envCode;

    /**
     * 环境名称
     */
    @Schema(description = "环境名称")
    private String envName;

    /**
     * 基础 URL
     */
    @Schema(description = "基础 URL")
    private String baseUrl;

    // 变量值可能含敏感信息，禁止进入日志
    /**
     * 环境变量
     */
    @ToString.Exclude
    @Schema(description = "环境变量")
    private List<ExecutionVariable> variables;

    /**
     * 前置条件文本
     */
    @Schema(description = "前置条件文本")
    private String preCondition;

    /**
     * 数据集 ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "数据集 ID",
            type = "string")
    private Long dataSetId;

    /**
     * 数据集名称
     */
    @Schema(description = "数据集名称")
    private String dataSetName;

    // 测试数据可能含账号密码，禁止进入日志
    /**
     * 数据集键值
     */
    @ToString.Exclude
    @Schema(description = "数据集键值")
    private Map<String, Object> caseData;

    /**
     * 上下文告警
     */
    @Schema(description = "上下文告警")
    private List<String> contextWarnings;

    /**
     * 调试会话 ID，普通执行为空
     */
    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "调试会话 ID",
            type = "string")
    private Long debugSessionId;

    // 登录配置含测试账号明文密码，禁止进入日志
    /**
     * 目标系统登录配置，仅当用例包含登录步骤时下发
     */
    @ToString.Exclude
    @Schema(description = "目标系统登录配置，仅当用例包含登录步骤时下发")
    private TestLoginConfig loginConfig;

    /**
     * 由执行指令构建消息
     *
     * @param command 执行指令
     * @return 任务执行指令消息
     */
    public static TaskExecuteMessage from(TaskExecutionCommand command) {
        return BeanCopyUtils.copy(command, TaskExecuteMessage.class, (source, target) -> {
            target.setSteps(Objects.isNull(source.steps()) ? List.of() : source.steps().stream()
                    .filter(Objects::nonNull)
                    .map(TaskExecuteMessage::toStepMessage)
                    .toList());
            target.setVariables(Objects.isNull(source.variables()) ? List.of() : source.variables());
            target.setCaseData(Objects.isNull(source.caseData()) ? Map.of() : source.caseData());
            target.setContextWarnings(Objects.isNull(source.contextWarnings())
                    ? List.of() : source.contextWarnings());
        });
    }

    /**
     * 可执行步骤转消息步骤
     *
     * @param step 可执行步骤
     * @return 指令步骤消息
     */
    private static TaskExecuteStepMessage toStepMessage(ExecutableStep step) {
        return BeanCopyUtils.copy(step, TaskExecuteStepMessage.class);
    }
}
