package com.dwl.web.code_analysis.controller;

import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.result.PageResult;
import com.dwl.common.result.R;
import com.dwl.service.code_analysis.application.query.*;
import com.dwl.service.code_analysis.application.service.ChangeAnalysisQueryService;
import com.dwl.service.code_analysis.application.vo.scope.AffectedCaseVO;
import com.dwl.service.code_analysis.application.vo.analysis.ChangeAnalysisDetailVO;
import com.dwl.service.code_analysis.application.vo.analysis.ChangeAnalysisDiffVO;
import com.dwl.service.code_analysis.application.vo.analysis.ChangeAnalysisStatisticsVO;
import com.dwl.service.code_analysis.application.vo.analysis.ChangeAnalysisVO;
import com.dwl.service.code_analysis.application.vo.scope.RiskAssessmentVO;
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
 * 变更分析查询动作提供器
 * <p>
 * 代码分析域变更分析的只读动作，动作编码沿用 changeAnalysis.*；
 * 仅依赖 ChangeAnalysisQueryService，写操作见 {@link ChangeAnalysisCommandActionProvider}
 *
 * @Author ByDWL
 */
@ApiDomain(resource = "changeAnalysis")
@RequiredArgsConstructor
@Tag(name = "变更分析", description = """
        变更分析查询动作提供器
        
        代码分析域变更分析的只读动作，动作编码沿用 changeAnalysis.*；
        仅依赖 ChangeAnalysisQueryService，写操作见 ChangeAnalysisCommandActionProvider
        """)
public class ChangeAnalysisQueryActionProvider implements ApiActionProvider {

    /** 协作依赖：{@link ChangeAnalysisQueryService} */
    private final ChangeAnalysisQueryService changeAnalysisQueryService;

    /**
     * 分页查询变更分析
     *
     * @param repoId        仓库 ID
     * @param branch        分支名
     * @param riskLevel     风险等级
     * @param status        状态
     * @param triggerSource 触发来源
     * @param pageNum       页码
     * @param pageSize      每页条数
     * @return 分页结果
     */
    @ApiAction
    @Operation(summary = "分页查询变更分析", description = "分页查询变更分析")
    public R<PageResult<ChangeAnalysisVO>> page(
            @RequestParam(required = false) Long repoId,
            @RequestParam(required = false) String branch,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String triggerSource,
            @RequestParam(defaultValue = DEFAULT_PAGE_NUM_VALUE) int pageNum,
            @RequestParam(defaultValue = DEFAULT_PAGE_SIZE_VALUE) int pageSize) {
        ChangeAnalysisPageQuery query = ChangeAnalysisPageQuery.builder()
                .repoId(repoId)
                .branch(branch)
                .riskLevel(riskLevel)
                .status(status)
                .triggerSource(triggerSource)
                .pageNum(pageNum)
                .pageSize(pageSize)
                .build();
        return R.ok(changeAnalysisQueryService.page(query));
    }

    /**
     * 查询变更分析统计概览
     *
     * @param repoId        仓库 ID
     * @param branch        分支名
     * @param triggerSource 触发来源
     * @return 统计概览
     */
    @ApiAction
    @Operation(summary = "查询变更分析统计概览", description = "按状态、生效风险等级与触发来源统计变更分析数量")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功")
    })
    public R<ChangeAnalysisStatisticsVO> statistics(
            @RequestParam(required = false) Long repoId,
            @RequestParam(required = false) String branch,
            @RequestParam(required = false) String triggerSource) {
        ChangeAnalysisStatisticsQuery query = ChangeAnalysisStatisticsQuery.builder()
                .repoId(repoId)
                .branch(branch)
                .triggerSource(triggerSource)
                .build();
        return R.ok(changeAnalysisQueryService.statistics(query));
    }

    /**
     * 查询仓库分支列表
     *
     * @param repoId 仓库 ID
     * @return 分支名列表
     */
    @ApiAction
    @Operation(summary = "查询仓库分支列表", description = "查询仓库默认分支与已入库提交涉及的分支，默认分支置首")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "仓库不存在")
    })
    public R<List<String>> listBranches(
            @RequestParam Long repoId) {
        return R.ok(changeAnalysisQueryService.listBranches(repoId));
    }

    /**
     * 查询变更分析详情
     *
     * @param id 分析 ID
     * @return 变更分析详情
     */
    @ApiAction
    @Operation(summary = "查询变更分析详情", description = "查询变更分析详情（含影响范围与关联提交）")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "变更分析不存在")
    })
    public R<ChangeAnalysisDetailVO> getDetail(
            @RequestParam Long id) {
        return R.ok(changeAnalysisQueryService.getDetail(
                ChangeAnalysisDetailQuery.builder().analysisId(id).build()));
    }

    /**
     * 查询变更分析差异
     *
     * @param id 分析 ID
     * @return 脱敏补丁与截断标记
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_ANALYSIS_READ)
    @Operation(summary = "查询变更分析差异", description = """
            返回落库的脱敏补丁文本与是否截断，供 Agent 只读工具与详情展示复用；
            旧分析没有补丁时返回空字符串，分析不存在返回 6001
            """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "变更分析不存在")
    })
    public R<ChangeAnalysisDiffVO> getDiff(
            @RequestParam Long id) {
        return R.ok(changeAnalysisQueryService.getDiff(id));
    }

    /**
     * 分页查询风险评估
     *
     * @param repoId    仓库 ID
     * @param branch    分支名
     * @param riskLevel 生效风险等级
     * @param pageNum   页码
     * @param pageSize  每页条数
     * @return 风险评估分页结果
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_ANALYSIS_READ)
    @Operation(summary = "分页查询风险评估", description = "分页查询已完成变更分析的风险评分与风险因素，按风险分数倒序")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "分页参数或风险等级不合法")
    })
    public R<PageResult<RiskAssessmentVO>> pageRiskAssessment(
            @RequestParam(required = false) Long repoId,
            @RequestParam(required = false) String branch,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(defaultValue = DEFAULT_PAGE_NUM_VALUE) int pageNum,
            @RequestParam(defaultValue = DEFAULT_PAGE_SIZE_VALUE) int pageSize) {
        RiskAssessmentPageQuery query = RiskAssessmentPageQuery.builder()
                .repoId(repoId)
                .branch(branch)
                .riskLevel(riskLevel)
                .pageNum(pageNum)
                .pageSize(pageSize)
                .build();
        return R.ok(changeAnalysisQueryService.pageRiskAssessment(query));
    }

    /**
     * 分页查询受影响用例
     *
     * @param id             分析 ID
     * @param affectedType   影响类型
     * @param handlingStatus 处理状态
     * @param keyword        用例编号/名称关键字
     * @param pageNum        页码
     * @param pageSize       每页条数
     * @return 受影响用例分页结果
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_ANALYSIS_READ)
    @Operation(summary = "分页查询受影响用例", description = "分页查询变更分析关联的受影响用例，含影响类型、自动化状态与推荐动作")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "变更分析不存在、分页参数或枚举值不合法")
    })
    public R<PageResult<AffectedCaseVO>> pageAffectedCases(
            @RequestParam Long id,
            @RequestParam(required = false) String affectedType,
            @RequestParam(required = false) String handlingStatus,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = DEFAULT_PAGE_NUM_VALUE) int pageNum,
            @RequestParam(defaultValue = DEFAULT_PAGE_SIZE_VALUE) int pageSize) {
        AffectedCasePageQuery query = AffectedCasePageQuery.builder()
                .analysisId(id)
                .affectedType(affectedType)
                .handlingStatus(handlingStatus)
                .keyword(keyword)
                .pageNum(pageNum)
                .pageSize(pageSize)
                .build();
        return R.ok(changeAnalysisQueryService.pageAffectedCases(query));
    }
}
