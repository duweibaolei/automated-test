package com.dwl.service.agent.application.service;

import com.dwl.ai.client.dto.agent.AgentRunResult;
import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.agent.application.command.AgentRunStartCommand;
import com.dwl.service.agent.application.handler.AgentRunCommandHandler;
import com.dwl.service.agent.application.handler.AgentRunQueryHandler;
import com.dwl.service.agent.application.vo.AgentRunAcceptedVO;
import com.dwl.service.agent.application.vo.AgentRunResultVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Agent 编排应用服务
 * <p>
 * Agent 编排的读写入口：触发交给命令处理器，轮询由查询处理器读取，终态回写再由命令处理器完成；
 * 控制器只依赖本服务，不直接接触 Handler
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        Agent 编排应用服务
        
        Agent 编排的读写入口：触发交给命令处理器，轮询由查询处理器读取，终态回写再由命令处理器完成；
        控制器只依赖本服务，不直接接触 Handler
        """)
public class AgentRunApplicationService implements ApplicationService {

    /** 协作依赖：{@link AgentRunCommandHandler} */
    private final AgentRunCommandHandler agentRunCommandHandler;
    /** 协作依赖：{@link AgentRunQueryHandler} */
    private final AgentRunQueryHandler agentRunQueryHandler;

    /**
     * 触发异步编排
     *
     * @param command 触发编排命令
     * @return 受理结果
     */
    public AgentRunAcceptedVO submit(AgentRunStartCommand command) {
        return agentRunCommandHandler.handle(command);
    }

    /**
     * 轮询编排结果
     * <p>
     * 首次读到终态时由命令处理器幂等回写，重复轮询不重复落库
     *
     * @param runId 编排运行 ID
     * @return 运行结果视图对象
     */
    public AgentRunResultVO getRun(String runId) {
        AgentRunResult result = agentRunQueryHandler.fetch(runId);
        agentRunCommandHandler.writeBackIfTerminal(runId, result);
        return agentRunQueryHandler.toVO(runId, result);
    }
}
