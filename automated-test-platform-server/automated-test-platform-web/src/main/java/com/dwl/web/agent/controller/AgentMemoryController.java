package com.dwl.web.agent.controller;

import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.result.PageResult;
import com.dwl.common.result.R;
import com.dwl.service.agent.application.query.AgentMemoryPageQuery;
import com.dwl.service.agent.application.service.AgentMemoryApplicationService;
import com.dwl.service.agent.application.vo.AgentMemoryVO;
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

import static com.dwl.common.constant.common.PageConstant.DEFAULT_PAGE_NUM_VALUE;
import static com.dwl.common.constant.common.PageConstant.DEFAULT_PAGE_SIZE_VALUE;

/**
 * Agent 记忆查询控制器
 * <p>
 * 只读接口：分页查询长期记忆；记忆除展示外，还会被语义召回注入摘要、风险评估与用例生成，
 * 但查询接口本身不写库也不触发召回；查询要求 test:memory:read
 *
 * @Author ByDWL
 */
@ApiDomain
@RequiredArgsConstructor
@Tag(name = "Agent 记忆", description = """
        Agent 记忆查询控制器
        
        只读接口：分页查询长期记忆；记忆除展示外，还会被语义召回注入摘要、风险评估与用例生成，
        但查询接口本身不写库也不触发召回；查询要求 test:memory:read
        """)
public class AgentMemoryController implements ApiActionProvider {

    /** 协作依赖：{@link AgentMemoryApplicationService} */
    private final AgentMemoryApplicationService agentMemoryApplicationService;

    /**
     * 分页查询记忆
     *
     * @param sourceType 来源类型
     * @param memoryType 记忆类型
     * @param keyword    模式键关键字
     * @param pageNum    页码
     * @param pageSize   每页条数
     * @return 记忆分页结果
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_MEMORY_READ)
    @Operation(summary = "分页查询 Agent 记忆", description = """
            按来源类型、记忆类型与模式键关键字分页查询长期记忆；记忆会被语义召回注入编排，
            但本接口只读；分页参数非法返回 400
            """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "分页参数不合法")
    })
    public R<PageResult<AgentMemoryVO>> pageMemories(
            @RequestParam(required = false) String sourceType,
            @RequestParam(required = false) String memoryType,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = DEFAULT_PAGE_NUM_VALUE) int pageNum,
            @RequestParam(defaultValue = DEFAULT_PAGE_SIZE_VALUE) int pageSize) {
        AgentMemoryPageQuery query = AgentMemoryPageQuery.builder()
                .sourceType(sourceType)
                .memoryType(memoryType)
                .keyword(keyword)
                .pageNum(pageNum)
                .pageSize(pageSize)
                .build();
        return R.ok(agentMemoryApplicationService.page(query));
    }
}
