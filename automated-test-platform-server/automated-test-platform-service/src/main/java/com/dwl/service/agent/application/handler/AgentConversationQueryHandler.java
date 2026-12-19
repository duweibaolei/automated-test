package com.dwl.service.agent.application.handler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.page.PageQueryExecutor;
import com.dwl.common.result.PageResult;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.agent.infrastructure.dto.AgentSessionSummaryRow;
import com.dwl.dao.agent.mapper.AgentConversationMapper;
import com.dwl.dao.agent.mapper.AgentToolCallMapper;
import com.dwl.model.domain.agent.aggregate.AgentConversation;
import com.dwl.model.domain.agent.entity.AgentToolCall;
import com.dwl.service.agent.application.query.AgentConversationPageQuery;
import com.dwl.service.agent.application.vo.AgentConversationMessageVO;
import com.dwl.service.agent.application.vo.AgentConversationSessionVO;
import com.dwl.service.agent.application.vo.AgentToolCallVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * Agent 会话查询处理器
 * <p>
 * CQRS 读操作：会话列表按 sessionId 聚合，会话详情读取消息，另按 runId 读取工具调用；
 * 读路径直接使用本域 Mapper 组装 VO，不跨聚合校验，也不写库
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        Agent 会话查询处理器
        
        CQRS 读操作：会话列表按 sessionId 聚合，会话详情读取消息，另按 runId 读取工具调用；读路径直接使用本域 Mapper 组装 VO，不跨聚合校验，也不写库
        """)
public class AgentConversationQueryHandler {

    private final AgentConversationMapper agentConversationMapper;
    private final AgentToolCallMapper agentToolCallMapper;

    /**
     * 分页查询会话汇总
     *
     * @param query 会话分页查询
     * @return 会话汇总分页结果
     */
    public PageResult<AgentConversationSessionVO> handle(AgentConversationPageQuery query) {
        String keyword = StringUtils.isNotNull(query.getKeyword()) ? query.getKeyword().trim() : null;
        return PageQueryExecutor.executeBatch(query,
                page -> agentConversationMapper.selectSessionSummaries(page, keyword),
                this::assembleSessionVos);
    }

    /**
     * 过滤空行并复制为会话汇总视图
     *
     * @param rows 当页会话汇总行
     * @return 会话汇总视图列表
     */
    private List<AgentConversationSessionVO> assembleSessionVos(List<AgentSessionSummaryRow> rows) {
        List<AgentSessionSummaryRow> nonNullRows = rows.stream().filter(Objects::nonNull).toList();
        return BeanCopyUtils.copyList(nonNullRows, AgentConversationSessionVO.class);
    }

    /**
     * 查询会话下的全部消息
     * <p>
     * 按创建时间升序返回，同一时间按主键升序，保证多次 run 的先后顺序稳定
     *
     * @param sessionId 会话 ID
     * @return 会话消息列表
     */
    public List<AgentConversationMessageVO> listMessages(String sessionId) {
        if (!StringUtils.isNotNull(sessionId)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "sessionId 不能为空");
        }
        List<AgentConversation> conversations = agentConversationMapper.selectList(
                new LambdaQueryWrapper<AgentConversation>()
                        .eq(AgentConversation::getSessionId, sessionId)
                        .orderByAsc(AgentConversation::getCreatedAt)
                        .orderByAsc(AgentConversation::getId));
        List<AgentConversation> nonNullConversations = conversations.stream()
                .filter(Objects::nonNull)
                .toList();
        return BeanCopyUtils.copyList(nonNullConversations, AgentConversationMessageVO.class);
    }

    /**
     * 查询编排运行的工具调用留痕
     *
     * @param runId 编排运行 ID
     * @return 工具调用列表
     */
    public List<AgentToolCallVO> listToolCalls(String runId) {
        if (!StringUtils.isNotNull(runId)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "runId 不能为空");
        }
        List<AgentToolCall> toolCalls = agentToolCallMapper.selectList(
                new LambdaQueryWrapper<AgentToolCall>()
                        .eq(AgentToolCall::getRunId, runId)
                        .orderByAsc(AgentToolCall::getCreatedAt)
                        .orderByAsc(AgentToolCall::getId));
        List<AgentToolCall> nonNullToolCalls = toolCalls.stream().filter(Objects::nonNull).toList();
        return BeanCopyUtils.copyList(nonNullToolCalls, AgentToolCallVO.class);
    }
}
