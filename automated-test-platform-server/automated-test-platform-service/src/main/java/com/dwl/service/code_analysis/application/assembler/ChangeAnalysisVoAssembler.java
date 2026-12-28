package com.dwl.service.code_analysis.application.assembler;

import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.aggregate.GitCommit;
import com.dwl.model.domain.code_analysis.entity.AffectedScope;
import com.dwl.service.code_analysis.application.support.AnalysisJsonAssembler;
import com.dwl.service.code_analysis.application.vo.analysis.ChangeAnalysisDetailVO;
import com.dwl.service.code_analysis.application.vo.scope.AffectedScopeVO;
import com.dwl.service.code_analysis.application.vo.analysis.ChangeAnalysisVO;
import com.dwl.service.code_analysis.application.vo.git.GitCommitVO;

import java.util.Objects;

/**
 * 变更分析 VO 装配器
 * <p>
 * 集中变更分析相关的实体到 VO 映射，供分页与详情两个查询处理器共用，
 * 字段变更时只需要修改一处
 *
 * @Author ByDWL
 */
public final class ChangeAnalysisVoAssembler {

    private ChangeAnalysisVoAssembler() {
    }

    /**
     * 聚合根转 VO
     *
     * @param changeAnalysis 变更分析聚合根
     * @return 变更分析 VO
     */
    public static ChangeAnalysisVO toAnalysisVO(ChangeAnalysis changeAnalysis) {
        return BeanCopyUtils.copy(changeAnalysis, ChangeAnalysisVO.class);
    }

    /**
     * 为详情 VO 补齐分析结果完整性字段
     * <p>
     * 变更文件列表、变更规模、差异补丁截断标记与风险评分依据只在详情返回；
     * 影响范围数量上限的引擎侧截断标记由 proto 契约变更后承接，这里只透出已持久化的差异补丁截断
     *
     * @param builder  详情 VO 构建器
     * @param analysis 变更分析聚合根
     */
    public static void attachCompleteness(ChangeAnalysisDetailVO.ChangeAnalysisDetailVOBuilder builder,
                                          ChangeAnalysis analysis) {
        builder.changedFilePaths(AnalysisJsonAssembler.parsePaths(analysis.getChangedFileList()))
                .changedFiles(analysis.getChangedFiles())
                .additions(analysis.getAdditions())
                .deletions(analysis.getDeletions())
                .diffTruncated(Objects.equals(analysis.getDiffPatchTruncated(), 1))
                .riskScore(analysis.getRiskScore())
                .riskFactors(RiskAssessmentAssembler.parseRiskFactors(analysis.getRiskFactors()));
    }

    /**
     * 影响范围实体转 VO
     *
     * @param scope 影响范围实体
     * @return 影响范围 VO
     */
    public static AffectedScopeVO toScopeVO(AffectedScope scope) {
        return BeanCopyUtils.copy(scope, AffectedScopeVO.class,
                (source, target) -> target.setSelectionReason(buildSelectionReason(source)));
    }

    /**
     * 生成影响范围入选说明
     * <p>
     * 人工条目优先展示人工原因，自动条目沿用影响类型推导
     *
     * @param scope 影响范围实体
     * @return 入选说明
     */
    private static String buildSelectionReason(AffectedScope scope) {
        if (scope.isManuallyAdded()) {
            return Objects.isNull(scope.getManualReason()) || scope.getManualReason().isBlank()
                    ? "人工新增" : "人工新增：" + scope.getManualReason();
        }
        if (scope.isManual()) {
            return Objects.isNull(scope.getManualReason()) || scope.getManualReason().isBlank()
                    ? "人工调整" : "人工调整：" + scope.getManualReason();
        }
        return scope.regressionSelectionReason();
    }

    /**
     * 提交记录聚合根转 VO
     *
     * @param commit 提交记录聚合根
     * @return 提交记录 VO
     */
    public static GitCommitVO toCommitVO(GitCommit commit) {
        return BeanCopyUtils.copy(commit, GitCommitVO.class);
    }
}
