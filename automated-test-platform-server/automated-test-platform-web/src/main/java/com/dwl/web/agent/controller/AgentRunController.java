package com.dwl.web.agent.controller;

import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.result.R;
import com.dwl.service.agent.application.command.AgentRunStartCommand;
import com.dwl.service.agent.application.service.AgentRunApplicationService;
import com.dwl.service.agent.application.vo.AgentRunAcceptedVO;
import com.dwl.service.agent.application.vo.AgentRunResultVO;
import com.dwl.web.action.ApiAction;
import com.dwl.web.action.ApiActionProvider;
import com.dwl.web.action.ApiDomain;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Agent 编排控制器
 * <p>
 * 触发 AI 异步编排与轮询运行结果；触发要求 test:agent:write，轮询要求 test:agent:read
 * <p>
 * Controller 只依赖 AgentRunApplicationService，不直接接触 Handler
 *
 * @Author ByDWL
 */
@ApiDomain
@RequiredArgsConstructor
@Tag(name = "Agent 编排", description = """
        Agent 编排控制器
        
        触发 AI 异步编排与轮询运行结果；触发要求 test:agent:write，轮询要求 test:agent:read
        
        Controller 只依赖 AgentRunApplicationService，不直接接触 Handler
        """)
public class AgentRunController implements ApiActionProvider {

    /** 协作依赖：{@link AgentRunApplicationService} */
    private final AgentRunApplicationService agentRunApplicationService;

    /**
     * 触发 AI 异步编排
     *
     * @param command 触发编排命令
     * @return 受理结果，含服务端生成的 runId
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_AGENT_WRITE)
    @Operation(summary = "触发 AI 异步编排", description = """
            服务端生成 runId 并立即返回受理结果，由 AI 后台编排；相同 runId 不会二次编排；
            AI 不可用/超时/返回异常分别返回 5002/5003/5004
            """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "受理成功"),
            @ApiResponse(responseCode = "500", description = "AI 服务异常")
    })
    public R<AgentRunAcceptedVO> submitRun(@Valid @RequestBody AgentRunStartCommand command) {
        return R.ok(agentRunApplicationService.submit(command));
    }

    /**
     * 轮询 Agent 运行结果
     *
     * @param runId 编排运行 ID
     * @return 运行结果；终态时回写对话、记忆与工具调用
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_AGENT_READ)
    @Operation(summary = "轮询 Agent 运行结果", description = """
            按 runId 返回运行结果；首次读到终态（success/partial/failed）时幂等回写
            agent_conversation 汇总行、agent_memory 与 agent_tool_call，重复轮询不重复落库；
            runId 格式非法返回 400，AI 侧运行不存在返回 404
            """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "runId 不合法、运行不存在或 AI 服务异常")
    })
    public R<AgentRunResultVO> getRun(
            @RequestParam String runId) {
        return R.ok(agentRunApplicationService.getRun(runId));
    }
}
