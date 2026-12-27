package com.dwl.web.agent.controller;

import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.result.PageResult;
import com.dwl.common.result.R;
import com.dwl.service.agent.application.query.AgentConversationPageQuery;
import com.dwl.service.agent.application.service.AgentConversationApplicationService;
import com.dwl.service.agent.application.vo.AgentConversationMessageVO;
import com.dwl.service.agent.application.vo.AgentConversationSessionVO;
import com.dwl.service.agent.application.vo.AgentToolCallVO;
import com.dwl.web.action.ApiAction;
import com.dwl.web.action.ApiActionProvider;
import com.dwl.web.action.ApiDomain;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

import static com.dwl.common.constant.common.PageConstant.DEFAULT_PAGE_NUM_VALUE;
import static com.dwl.common.constant.common.PageConstant.DEFAULT_PAGE_SIZE_VALUE;

/**
 * Agent 会话查询控制器
 * <p>
 * 读侧接口：会话列表按 sessionId 聚合，会话详情读取消息，另按 runId 读取工具调用；
 * 会话查看要求 test:conversation:read，工具调用详情要求 test:conversation:detail
 *
 * @Author ByDWL
 */
@ApiDomain
@RequiredArgsConstructor
@Tag(name = "Agent 会话", description = """
        Agent 会话查询控制器
        
        读侧接口：会话列表按 sessionId 聚合，会话详情读取消息，另按 runId 读取工具调用；
        会话查看要求 test:conversation:read，工具调用详情要求 test:conversation:detail
        """)
public class AgentConversationController implements ApiActionProvider {

    /** 协作依赖：{@link AgentConversationApplicationService} */
    private final AgentConversationApplicationService agentConversationApplicationService;

    /**
     * 分页查询会话汇总
     *
     * @param keyword  会话 ID 关键字
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 会话汇总分页结果
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_CONVERSATION_READ)
    @Operation(summary = "分页查询会话汇总", description = """
            按 sessionId 聚合会话，返回运行次数、消息条数与最近活跃时间；
            分页参数非法返回 400
            """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "分页参数不合法")
    })
    public R<PageResult<AgentConversationSessionVO>> pageConversations(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = DEFAULT_PAGE_NUM_VALUE) int pageNum,
            @RequestParam(defaultValue = DEFAULT_PAGE_SIZE_VALUE) int pageSize) {
        AgentConversationPageQuery query = AgentConversationPageQuery.builder()
                .keyword(keyword)
                .pageNum(pageNum)
                .pageSize(pageSize)
                .build();
        return R.ok(agentConversationApplicationService.pageSessions(query));
    }

    /**
     * 查询会话下的全部消息
     *
     * @param sessionId 会话 ID
     * @return 会话消息列表
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_CONVERSATION_READ)
    @Operation(summary = "查询会话消息", description = """
            按创建时间升序返回会话下的全部消息，消息携带所属 runId 便于按多次运行归组；
            sessionId 为空返回 400
            """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "sessionId 为空")
    })
    public R<List<AgentConversationMessageVO>> listMessages(
            @RequestParam String sessionId) {
        return R.ok(agentConversationApplicationService.listMessages(sessionId));
    }

    /**
     * 查询编排运行的工具调用留痕
     *
     * @param runId 编排运行 ID
     * @return 工具调用列表
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_CONVERSATION_DETAIL)
    @Operation(summary = "查询运行的工具调用", description = "按 runId 返回落库的工具调用留痕，按创建时间升序；runId 为空返回 400")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "runId 为空")
    })
    public R<List<AgentToolCallVO>> listToolCalls(
            @RequestParam String runId) {
        return R.ok(agentConversationApplicationService.listToolCalls(runId));
    }
}
