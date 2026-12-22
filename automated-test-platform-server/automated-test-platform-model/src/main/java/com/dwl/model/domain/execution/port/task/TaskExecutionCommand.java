package com.dwl.model.domain.execution.port.task;

import com.dwl.model.domain.execution.port.context.ExecutableStep;
import com.dwl.model.domain.execution.port.result.ExecutionVariable;
import com.dwl.model.domain.test_management.port.login.TestLoginConfig;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 任务执行指令
 * <p>
 * 执行域投递给执行节点的单条执行指令，一条指令对应一条 task_execution 记录；
 * schemaVersion=2 起携带环境上下文、前置条件与测试数据，使节点仅凭消息即可执行
 *
 * @param taskId          任务 ID
 * @param executionId     执行记录 ID
 * @param caseId          用例 ID
 * @param caseNo          用例编号
 * @param caseName        用例名称
 * @param envId           执行环境 ID
 * @param browserType     浏览器类型
 * @param retryIndex      重试序号
 * @param steps           执行步骤
 * @param schemaVersion   消息契约版本
 * @param envCode         环境编码
 * @param envName         环境名称
 * @param baseUrl         基础 URL
 * @param variables       环境变量
 * @param preCondition    前置条件文本
 * @param dataSetId       数据集 ID
 * @param dataSetName     数据集名称
 * @param caseData        数据集键值
 * @param contextWarnings 上下文告警
 * @param loginConfig     目标系统登录配置，用例含登录步骤时下发
 * @Author ByDWL
 */
@Schema(description = """
        任务执行指令
        
        执行域投递给执行节点的单条执行指令，一条指令对应一条 task_execution 记录；
        schemaVersion=2 起携带环境上下文、前置条件与测试数据，使节点仅凭消息即可执行
        """)
public record TaskExecutionCommand(
        @Schema(description = "任务 ID") Long taskId,
        @Schema(description = "执行记录 ID") Long executionId,
        @Schema(description = "用例 ID") Long caseId,
        @Schema(description = "用例编号") String caseNo,
        @Schema(description = "用例名称") String caseName,
        @Schema(description = "执行环境 ID") Long envId,
        @Schema(description = "浏览器类型") String browserType,
        @Schema(description = "重试序号") Integer retryIndex,
        @Schema(description = "执行步骤") List<ExecutableStep> steps,
        @Schema(description = "消息契约版本") Integer schemaVersion,
        @Schema(description = "环境编码") String envCode,
        @Schema(description = "环境名称") String envName,
        @Schema(description = "基础 URL") String baseUrl,
        @Schema(description = "环境变量") List<ExecutionVariable> variables,
        @Schema(description = "前置条件文本") String preCondition,
        @Schema(description = "数据集 ID") Long dataSetId,
        @Schema(description = "数据集名称") String dataSetName,
        @Schema(description = "数据集键值") Map<String, Object> caseData,
        @Schema(description = "上下文告警") List<String> contextWarnings,
        @Schema(description = "目标系统登录配置，用例含登录步骤时下发") TestLoginConfig loginConfig
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
