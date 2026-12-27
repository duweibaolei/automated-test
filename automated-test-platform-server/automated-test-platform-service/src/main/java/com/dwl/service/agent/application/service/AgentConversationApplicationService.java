package com.dwl.service.agent.application.service;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.agent.application.handler.AgentConversationQueryHandler;
import com.dwl.service.agent.application.query.AgentConversationPageQuery;
import com.dwl.service.agent.application.vo.AgentConversationMessageVO;
import com.dwl.service.agent.application.vo.AgentConversationSessionVO;
import com.dwl.service.agent.application.vo.AgentToolCallVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Agent 会话查询应用服务
 * <p>
 * 会话查询的读入口，只委托查询处理器，不承载业务规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        Agent 会话查询应用服务
        
        会话查询的读入口，只委托查询处理器，不承载业务规则
        """)
public class AgentConversationApplicationService implements ApplicationService {

    /** 协作依赖：{@link AgentConversationQueryHandler} */
    private final AgentConversationQueryHandler agentConversationQueryHandler;

    /**
     * 分页查询会话汇总
     *
     * @param query 会话分页查询
     * @return 会话汇总分页结果
     */
    public PageResult<AgentConversationSessionVO> pageSessions(AgentConversationPageQuery query) {
        return agentConversationQueryHandler.handle(query);
    }

    /**
     * 查询会话下的全部消息
     *
     * @param sessionId 会话 ID
     * @return 会话消息列表
     */
    public List<AgentConversationMessageVO> listMessages(String sessionId) {
        return agentConversationQueryHandler.listMessages(sessionId);
    }

    /**
     * 查询编排运行的工具调用留痕
     *
     * @param runId 编排运行 ID
     * @return 工具调用列表
     */
    public List<AgentToolCallVO> listToolCalls(String runId) {
        return agentConversationQueryHandler.listToolCalls(runId);
    }
}
