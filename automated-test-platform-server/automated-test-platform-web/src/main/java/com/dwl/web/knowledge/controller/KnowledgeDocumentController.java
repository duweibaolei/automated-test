package com.dwl.web.knowledge.controller;

import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.result.PageResult;
import com.dwl.common.result.R;
import com.dwl.service.knowledge.application.command.IngestKnowledgeDocumentCommand;
import com.dwl.service.knowledge.application.query.KnowledgeDocumentPageQuery;
import com.dwl.service.knowledge.application.service.KnowledgeApplicationService;
import com.dwl.service.knowledge.application.vo.KnowledgeDocumentVO;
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

import static com.dwl.common.constant.common.PageConstant.DEFAULT_PAGE_NUM_VALUE;
import static com.dwl.common.constant.common.PageConstant.DEFAULT_PAGE_SIZE_VALUE;

/**
 * 知识文档控制器
 * <p>
 * 文档分页与入库接口；入库由 Java 单事务写文档与切片
 *
 * @Author ByDWL
 */
@ApiDomain
@RequiredArgsConstructor
@Tag(name = "知识文档", description = """
        知识文档控制器
        
        文档分页与入库接口；入库由 Java 单事务写文档与切片
        """)
public class KnowledgeDocumentController implements ApiActionProvider {

    /** 协作依赖：{@link KnowledgeApplicationService} */
    private final KnowledgeApplicationService knowledgeApplicationService;

    /**
     * 分页查询知识文档
     *
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @param baseId   知识库 ID
     * @param status   状态
     * @return 分页文档
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_KNOWLEDGE_READ)
    @Operation(summary = "分页查询知识文档", description = "分页查询知识文档")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "查询成功")})
    public R<PageResult<KnowledgeDocumentVO>> pageKnowledgeDocuments(
            @RequestParam(defaultValue = DEFAULT_PAGE_NUM_VALUE) int pageNum,
            @RequestParam(defaultValue = DEFAULT_PAGE_SIZE_VALUE) int pageSize,
            @RequestParam(required = false) Long baseId,
            @RequestParam(required = false) Integer status) {
        KnowledgeDocumentPageQuery query = KnowledgeDocumentPageQuery.builder()
                .pageNum(pageNum)
                .pageSize(pageSize)
                .baseId(baseId)
                .status(status)
                .build();
        return R.ok(knowledgeApplicationService.pageKnowledgeDocuments(query));
    }

    /**
     * 入库知识文档
     *
     * @param command 入库命令
     * @return 文档 ID
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_KNOWLEDGE_WRITE)
    @Operation(summary = "入库知识文档", description = "切分并向量化文档后写入知识库；相同内容重复入库返回原文档")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "入库成功"),
            @ApiResponse(responseCode = "500", description = "知识库不存在、已禁用或向量服务不可用")
    })
    public R<String> ingestKnowledgeDocument(@Valid @RequestBody IngestKnowledgeDocumentCommand command) {
        return R.ok(String.valueOf(knowledgeApplicationService.ingestKnowledgeDocument(command)));
    }
}
