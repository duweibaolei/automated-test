package com.dwl.service.code_analysis.application.handler.changeanalysis;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.code_analysis.ChangeAnalysisStatus;
import com.dwl.common.enums.code_analysis.RiskLevel;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.page.PageQueryExecutor;
import com.dwl.common.result.PageResult;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.code_analysis.mapper.AffectedScopeMapper;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisCommitMapper;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisMapper;
import com.dwl.dao.code_analysis.mapper.GitCommitMapper;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.aggregate.GitCommit;
import com.dwl.model.domain.code_analysis.entity.AffectedScope;
import com.dwl.model.domain.code_analysis.entity.ChangeAnalysisCommit;
import com.dwl.model.domain.code_analysis.port.AffectedCaseQueryPort;
import com.dwl.model.domain.code_analysis.port.AffectedCaseStatistics;
import com.dwl.service.code_analysis.application.assembler.RiskAssessmentAssembler;
import com.dwl.service.code_analysis.application.query.RiskAssessmentPageQuery;
import com.dwl.service.code_analysis.application.vo.RiskAssessmentVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.INVALID_RISK_LEVEL_MESSAGE_PREFIX;

/**
 * 风险评估分页查询处理器
 * <p>
 * CQRS 读操作处理器，风险分数与风险因素直接读取写入侧落库的结果，查询侧不再重复计算：
 * 数据库按 risk_score 倒序分页 (MySQL 中 NULL 排最后，历史未评分数据自然沉底)，
 * 再补齐提交信息、影响范围数量与受影响用例统计
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        风险评估分页查询处理器
        
        CQRS 读操作处理器，风险分数与风险因素直接读取写入侧落库的结果，查询侧不再重复计算：数据库按 risk_score 倒序分页 (MySQL 中 NULL 排最后，历史未评分数据自然沉底)，再补齐提交信息、影响范围数量与受影响用例统计
        """)
public class RiskAssessmentPageQueryHandler {

    private final ChangeAnalysisMapper changeAnalysisMapper;
    private final ChangeAnalysisCommitMapper changeAnalysisCommitMapper;
    private final GitCommitMapper gitCommitMapper;
    private final AffectedScopeMapper affectedScopeMapper;
    private final AffectedCaseQueryPort affectedCaseQueryPort;

    /**
     * 处理风险评估分页查询
     *
     * @param query 风险评估分页查询
     * @return 分页结果
     */
    public PageResult<RiskAssessmentVO> handle(RiskAssessmentPageQuery query) {
        validateQuery(query);

        // 分页与排序全部下推到数据库；MySQL 中 risk_score DESC 会把 NULL 排在最后
        return PageQueryExecutor.executeBatch(query,
                page -> changeAnalysisMapper.selectPage(page, buildWrapper(query)), this::assembleVos);
    }

    /**
     * 批量补齐提交、影响范围与受影响用例统计
     *
     * @param analyses 当页变更分析
     * @return 风险评估视图列表
     */
    private List<RiskAssessmentVO> assembleVos(List<ChangeAnalysis> analyses) {
        List<Long> analysisIds = analyses.stream()
                .map(ChangeAnalysis::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        Map<Long, List<GitCommit>> commitsByAnalysis = loadCommits(analysisIds);
        Map<Long, Integer> scopeCountByAnalysis = loadScopeCounts(analysisIds);
        Map<Long, AffectedCaseStatistics> loadedCaseStatistics =
                affectedCaseQueryPort.countByAnalysisIds(analysisIds);
        final Map<Long, AffectedCaseStatistics> caseStatisticsByAnalysis =
                Objects.isNull(loadedCaseStatistics) ? Map.of() : loadedCaseStatistics;

        List<RiskAssessmentVO> assessments = analyses.stream()
                .map(analysis -> RiskAssessmentAssembler.toRiskAssessmentVO(
                        analysis,
                        commitsByAnalysis.getOrDefault(analysis.getId(), List.of()),
                        scopeCountByAnalysis.getOrDefault(analysis.getId(), 0),
                        caseStatisticsByAnalysis.getOrDefault(analysis.getId(),
                                AffectedCaseStatistics.builder().build())))
                .collect(Collectors.toList());

        return assessments;
    }

    /**
     * 构建查询条件
     *
     * @param query 风险评估分页查询
     * @return 查询条件
     */
    private LambdaQueryWrapper<ChangeAnalysis> buildWrapper(RiskAssessmentPageQuery query) {
        LambdaQueryWrapper<ChangeAnalysis> wrapper = new LambdaQueryWrapper<ChangeAnalysis>()
                .eq(ChangeAnalysis::getStatus, ChangeAnalysisStatus.COMPLETED.getCode())
                .eq(Objects.nonNull(query.getRepoId()), ChangeAnalysis::getRepoId, query.getRepoId())
                .like(StringUtils.isNotNull(query.getBranch()), ChangeAnalysis::getBranch, query.getBranch())
                .and(StringUtils.isNotNull(query.getRiskLevel()), condition -> condition
                        .eq(ChangeAnalysis::getRiskLevelManual, query.getRiskLevel())
                        .or(nested -> nested
                                .isNull(ChangeAnalysis::getRiskLevelManual)
                                .eq(ChangeAnalysis::getRiskLevel, query.getRiskLevel())))
                .orderByDesc(ChangeAnalysis::getRiskScore)
                .orderByDesc(ChangeAnalysis::getCreatedAt)
                .orderByDesc(ChangeAnalysis::getId);
        return wrapper;
    }

    /**
     * 校验查询参数
     *
     * @param query 风险评估分页查询
     */
    private void validateQuery(RiskAssessmentPageQuery query) {
        if (StringUtils.isNotNull(query.getRiskLevel()) && !RiskLevel.exists(query.getRiskLevel())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, INVALID_RISK_LEVEL_MESSAGE_PREFIX + query.getRiskLevel());
        }
    }

    /**
     * 按分析分组加载关联提交
     *
     * @param analysisIds 分析 ID 列表
     * @return 分析 ID 到提交列表的映射
     */
    private Map<Long, List<GitCommit>> loadCommits(List<Long> analysisIds) {
        List<ChangeAnalysisCommit> relations = changeAnalysisCommitMapper.selectList(
                new LambdaQueryWrapper<ChangeAnalysisCommit>()
                        .in(ChangeAnalysisCommit::getAnalysisId, analysisIds));
        if (relations.isEmpty()) {
            return Map.of();
        }

        List<Long> commitIds = relations.stream()
                .map(ChangeAnalysisCommit::getCommitId)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, GitCommit> commitById = gitCommitMapper.selectList(
                        new LambdaQueryWrapper<GitCommit>().in(GitCommit::getId, commitIds))
                .stream()
                .collect(Collectors.toMap(GitCommit::getId, commit -> commit));

        Map<Long, List<GitCommit>> commitsByAnalysis = new HashMap<>();
        for (ChangeAnalysisCommit relation : relations) {
            GitCommit commit = commitById.get(relation.getCommitId());
            if (Objects.nonNull(commit)) {
                commitsByAnalysis.computeIfAbsent(relation.getAnalysisId(), key -> new ArrayList<>())
                        .add(commit);
            }
        }
        return commitsByAnalysis;
    }

    /**
     * 按分析统计影响范围数量
     *
     * @param analysisIds 分析 ID 列表
     * @return 分析 ID 到影响范围数量的映射
     */
    private Map<Long, Integer> loadScopeCounts(List<Long> analysisIds) {
        List<AffectedScope> scopes = affectedScopeMapper.selectList(
                new LambdaQueryWrapper<AffectedScope>()
                        .in(AffectedScope::getAnalysisId, analysisIds));
        Map<Long, Integer> counts = new HashMap<>();
        for (AffectedScope scope : scopes) {
            counts.merge(scope.getAnalysisId(), 1, Integer::sum);
        }
        return counts;
    }
}
