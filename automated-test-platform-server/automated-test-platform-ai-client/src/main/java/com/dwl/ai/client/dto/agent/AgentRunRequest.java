package com.dwl.ai.client.dto.agent;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * Agent 编排请求
 * <p>
 * 对齐 AI 服务 app/agents/contracts/request.py 的 AgentRunRequest，字段以 camelCase 传输。
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        Agent 编排请求
        
        对齐 AI 服务 app/agents/contracts/request.py 的 AgentRunRequest，字段以 camelCase 传输。
        """)
public class AgentRunRequest {

    /**
     * 编排运行 ID，由调用方生成并作为 AI 侧幂等键
     */
    @Schema(description = "编排运行 ID，由调用方生成并作为 AI 侧幂等键")
    private String runId;

    /**
     * 会话 ID
     */
    @Schema(description = "会话 ID")
    private String sessionId;

    /**
     * 用户输入文本
     */
    @Schema(description = "用户输入文本")
    private String text;

    /**
     * 显式意图列表
     */
    @Schema(description = "显式意图列表")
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
