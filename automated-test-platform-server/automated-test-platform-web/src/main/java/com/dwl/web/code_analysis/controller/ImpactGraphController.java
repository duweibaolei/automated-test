package com.dwl.web.code_analysis.controller;

import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.result.R;
import com.dwl.service.code_analysis.application.query.impactgraph.ImpactGraphQuery;
import com.dwl.service.code_analysis.application.service.ChangeAnalysisQueryService;
import com.dwl.service.code_analysis.application.vo.impactgraph.ImpactGraphVO;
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

/**
 * 影响关系图控制器
 * <p>
 * 代码分析域影响关系图只读动作，对外动作编码固定为 analysis.getImpactGraph，
 * 不改变既有变更分析接口契约
 *
 * @Author ByDWL
 */
@ApiDomain(resource = "analysis")
@RequiredArgsConstructor
@Tag(name = "影响关系图", description = """
        影响关系图控制器
        
        代码分析域影响关系图只读动作，对外动作编码固定为 analysis.getImpactGraph，
        不改变既有变更分析接口契约
        """)
public class ImpactGraphController implements ApiActionProvider {

    /** 协作依赖：{@link ChangeAnalysisQueryService} */
    private final ChangeAnalysisQueryService changeAnalysisQueryService;

    /**
     * 查询影响关系图
     *
     * @param id 分析 ID
     * @return 节点、边与元信息
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_ANALYSIS_READ)
    @Operation(summary = "查询影响关系图", description = """
            返回变更文件到影响范围的节点、边与元信息；
            影响范围没有关联文件时退化为变更文件到该范围的星形图
            """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "变更分析不存在")
    })
    public R<ImpactGraphVO> getImpactGraph(
            @RequestParam Long id) {
        return R.ok(changeAnalysisQueryService.getImpactGraph(
                ImpactGraphQuery.builder().analysisId(id).build()));
    }
}
