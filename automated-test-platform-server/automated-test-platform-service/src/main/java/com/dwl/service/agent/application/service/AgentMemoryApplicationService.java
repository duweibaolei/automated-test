package com.dwl.service.agent.application.service;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.agent.application.handler.AgentMemoryQueryHandler;
import com.dwl.service.agent.application.query.AgentMemoryPageQuery;
import com.dwl.service.agent.application.vo.AgentMemoryVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Agent 记忆应用服务
 * <p>
 * 记忆查询的读入口，只委托查询处理器，不承载业务规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        Agent 记忆应用服务
        
        记忆查询的读入口，只委托查询处理器，不承载业务规则
        """)
public class AgentMemoryApplicationService implements ApplicationService {

    /** 协作依赖：{@link AgentMemoryQueryHandler} */
    private final AgentMemoryQueryHandler agentMemoryQueryHandler;

    /**
     * 分页查询记忆
     *
     * @param query 记忆分页查询
     * @return 记忆分页结果
     */
    public PageResult<AgentMemoryVO> page(AgentMemoryPageQuery query) {
        return agentMemoryQueryHandler.handle(query);
    }
}
