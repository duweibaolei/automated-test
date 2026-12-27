package com.dwl.web.knowledge.controller;

import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.result.R;
import com.dwl.service.knowledge.application.query.KnowledgeSearchQuery;
import com.dwl.service.knowledge.application.service.KnowledgeApplicationService;
import com.dwl.service.knowledge.application.vo.KnowledgeSearchVO;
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

/**
 * 知识检索控制器
 * <p>
 * 检索只返回切片与分数，正文由后台回表补齐
 *
 * @Author ByDWL
 */
@ApiDomain
@RequiredArgsConstructor
@Tag(name = "知识检索", description = """
        知识检索控制器
        
        检索只返回切片与分数，正文由后台回表补齐
        """)
public class KnowledgeSearchController implements ApiActionProvider {

    /** 协作依赖：{@link KnowledgeApplicationService} */
    private final KnowledgeApplicationService knowledgeApplicationService;

    /**
     * 执行知识检索
     *
     * @param query 检索查询
     * @return 检索视图
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_KNOWLEDGE_SEARCH)
    @Operation(summary = "知识语义检索", description = "在指定知识库内做语义检索，返回切片正文与相似度")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "检索成功"),
            @ApiResponse(responseCode = "500", description = "向量服务不可用")
    })
    public R<KnowledgeSearchVO> search(@Valid @RequestBody KnowledgeSearchQuery query) {
        return R.ok(knowledgeApplicationService.search(query));
    }
}
