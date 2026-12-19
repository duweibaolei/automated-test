package com.dwl.service.agent.application.handler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.page.PageQueryExecutor;
import com.dwl.common.result.PageResult;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.agent.mapper.AgentMemoryMapper;
import com.dwl.model.domain.agent.aggregate.AgentMemory;
import com.dwl.service.agent.application.query.AgentMemoryPageQuery;
import com.dwl.service.agent.application.vo.AgentMemoryVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Agent 记忆查询处理器
 * <p>
 * CQRS 读操作：直接使用本域 Mapper 分页查询记忆并组装 VO，不写库也不触发语义召回
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        Agent 记忆查询处理器
        
        CQRS 读操作：直接使用本域 Mapper 分页查询记忆并组装 VO，不写库也不触发语义召回
        """)
public class AgentMemoryQueryHandler {

    private final AgentMemoryMapper agentMemoryMapper;

    /**
     * 分页查询记忆
     *
     * @param query 记忆分页查询
     * @return 记忆分页结果
     */
    public PageResult<AgentMemoryVO> handle(AgentMemoryPageQuery query) {
        LambdaQueryWrapper<AgentMemory> wrapper = new LambdaQueryWrapper<AgentMemory>()
                .eq(StringUtils.isNotNull(query.getSourceType()), AgentMemory::getSourceType, query.getSourceType())
                .eq(StringUtils.isNotNull(query.getMemoryType()), AgentMemory::getMemoryType, query.getMemoryType())
                .like(StringUtils.isNotNull(query.getKeyword()), AgentMemory::getPatternKey, query.getKeyword())
                .orderByDesc(AgentMemory::getUpdatedAt)
                .orderByDesc(AgentMemory::getId);

        return PageQueryExecutor.execute(agentMemoryMapper, query, wrapper,
                record -> BeanCopyUtils.copy(record, AgentMemoryVO.class));
    }
}
