package com.dwl.service.agent.application.command;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 触发 Agent 异步编排命令
 * <p>
 * 与 AI 服务 AgentRunRequest 的入参对齐，runId 由服务端生成，调用方无需传入
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        触发 Agent 异步编排命令
        
        与 AI 服务 AgentRunRequest 的入参对齐，runId 由服务端生成，调用方无需传入
        """)
public class AgentRunStartCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 会话 ID
     */
    @Schema(description = "会话 ID",
            example = "CA-20260704-0001")
    private String sessionId;

    /**
     * 用户输入文本
     */
    @Schema(description = "用户输入文本")
    private String text;

    /**
     * 显式意图列表，优先于文本识别
     */
    @Schema(description = "显式意图列表，优先于文本识别")
    private List<String> intents;

    /**
     * 变更文件路径列表
     */
    @Schema(description = "变更文件路径列表")
    private List<String> changedFiles;

    /**
     * 变更描述
     */
    @Schema(description = "变更描述")
    private String changeDescription;

    /**
     * 变更差异内容
     */
    @Schema(description = "变更差异内容")
    private String diffContent;

    /**
     * 用例名称
     */
    @Schema(description = "用例名称")
    private String caseName;

    /**
     * 错误信息
     */
    @Schema(description = "错误信息")
    private String errorMessage;

    /**
     * 执行日志
     */
    @Schema(description = "执行日志")
    private String executionLog;

    /**
     * 页面 URL
     */
    @Schema(description = "页面 URL")
    private String pageUrl;

    /**
     * 页面描述
     */
    @Schema(description = "页面描述")
    private String pageDescription;

    /**
     * 测试需求描述
     */
    @Schema(description = "测试需求描述")
    private String requirement;
}
