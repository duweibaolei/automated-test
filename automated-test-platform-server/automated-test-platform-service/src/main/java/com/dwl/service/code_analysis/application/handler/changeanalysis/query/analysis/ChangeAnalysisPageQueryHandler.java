package com.dwl.service.code_analysis.application.handler.changeanalysis.query.analysis;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.page.PageQueryExecutor;
import com.dwl.common.result.PageResult;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.code_analysis.mapper.AffectedScopeMapper;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisCommitMapper;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisMapper;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.entity.AffectedScope;
import com.dwl.model.domain.code_analysis.entity.ChangeAnalysisCommit;
import com.dwl.model.domain.code_analysis.policy.RegressionSelectionPolicy;
import com.dwl.model.domain.code_analysis.port.GitRepositoryInfoPort;
import com.dwl.service.code_analysis.application.assembler.ChangeAnalysisVoAssembler;
import com.dwl.service.code_analysis.application.query.ChangeAnalysisPageQuery;
import com.dwl.service.code_analysis.application.vo.analysis.ChangeAnalysisVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 变更分析分页查询处理器
 * <p>
 * CQRS 读操作处理器，直接查数据库组装 VO，不经过领域模型；
 * 分页后按页内 ID 批量补齐仓库名称、提交数与影响范围数，避免逐条回查
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChangeAnalysisPageQueryHandler {

    /** 协作依赖：{@link ChangeAnalysisMapper} */
    private final ChangeAnalysisMapper changeAnalysisMapper;
    /** 协作依赖：{@link ChangeAnalysisCommitMapper} */
    private final ChangeAnalysisCommitMapper changeAnalysisCommitMapper;
    /** 协作依赖：{@link AffectedScopeMapper} */
    private final AffectedScopeMapper affectedScopeMapper;
    /** 协作依赖：{@link GitRepositoryInfoPort} */
    private final GitRepositoryInfoPort gitRepositoryInfoPort;

    /**
     * 处理变更分析分页查询
     *
     * @param query 变更分析分页查询
     * @return 分页结果
     */
    public PageResult<ChangeAnalysisVO> handle(ChangeAnalysisPageQuery query) {
        LambdaQueryWrapper<ChangeAnalysis> wrapper = new LambdaQueryWrapper<ChangeAnalysis>()
                .eq(Objects.nonNull(query.getRepoId()), ChangeAnalysis::getRepoId, query.getRepoId())
                .like(StringUtils.isNotNull(query.getBranch()), ChangeAnalysis::getBranch, query.getBranch())
                .eq(StringUtils.isNotNull(query.getRiskLevel()), ChangeAnalysis::getRiskLevel, query.getRiskLevel())
                .eq(StringUtils.isNotNull(query.getStatus()), ChangeAnalysis::getStatus, query.getStatus())
                .eq(StringUtils.isNotNull(query.getTriggerSource()),
                        ChangeAnalysis::getTriggerSource, query.getTriggerSource())
                .orderByDesc(ChangeAnalysis::getCreatedAt);

        return PageQueryExecutor.executeBatch(query,
                page -> changeAnalysisMapper.selectPage(page, wrapper), this::assembleVos);
    }

    /**
     * 批量补齐仓库名称、提交数与影响范围数
     *
     * @param analyses 当页变更分析
     * @return 变更分析视图列表
     */
    private List<ChangeAnalysisVO> assembleVos(List<ChangeAnalysis> analyses) {
        List<Long> analysisIds = analyses.stream()
                .map(ChangeAnalysis::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        List<Long> repoIds = analyses.stream()
                .map(ChangeAnalysis::getRepoId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, String> repoNames = gitRepositoryInfoPort.findRepoNames(repoIds);
        Map<Long, Integer> commitCounts = loadCommitCounts(analysisIds);
        Map<Long, Integer> scopeCounts = loadAffectedScopeCounts(analysisIds);

        return analyses.stream()
                .map(analysis -> {
                    ChangeAnalysisVO vo = ChangeAnalysisVoAssembler.toAnalysisVO(analysis);
                    vo.setRepoName(repoNames.get(analysis.getRepoId()));
                    vo.setCommitCount(commitCounts.getOrDefault(analysis.getId(), 0));
                    vo.setAffectedScopeCount(scopeCounts.getOrDefault(analysis.getId(), 0));
                    return vo;
                }).toList();
    }

    /**
     * 按分析统计关联提交数量
     *
     * @param analysisIds 分析 ID 列表
     * @return 分析 ID 到提交数量的映射
     */
    private Map<Long, Integer> loadCommitCounts(List<Long> analysisIds) {
        List<ChangeAnalysisCommit> relations = changeAnalysisCommitMapper.selectList(
                new LambdaQueryWrapper<ChangeAnalysisCommit>()
                        .select(ChangeAnalysisCommit::getAnalysisId)
                        .in(ChangeAnalysisCommit::getAnalysisId, analysisIds));
        Map<Long, Integer> counts = new HashMap<>();
        for (ChangeAnalysisCommit relation : relations) {
            counts.merge(relation.getAnalysisId(), 1, Integer::sum);
        }
        return counts;
    }

    /**
     * 按分析统计影响范围数量，符号级条目不计入
     * <p>
     * 复用 {@link RegressionSelectionPolicy#selectedByDefault(String)} 判定真实范围，
     * 与写侧 countRealAffectedScopes
     *
     * @param analysisIds 分析 ID 列表
     * @return 分析 ID 到影响范围数量的映射
     */
    private Map<Long, Integer> loadAffectedScopeCounts(List<Long> analysisIds) {
        List<AffectedScope> scopes = affectedScopeMapper.selectList(
                new LambdaQueryWrapper<AffectedScope>()
                        .select(AffectedScope::getAnalysisId, AffectedScope::getImpactKind)
                        .in(AffectedScope::getAnalysisId, analysisIds));
        Map<Long, Integer> counts = new HashMap<>();
        for (AffectedScope scope : scopes) {
            if (RegressionSelectionPolicy.selectedByDefault(scope.getImpactKind())) {
                counts.merge(scope.getAnalysisId(), 1, Integer::sum);
            }
        }
        return counts;
    }
}
