package com.dwl.service.code_analysis.application.handler.changeanalysis.query.analysis;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.code_analysis.mapper.AffectedScopeMapper;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisCommitMapper;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisMapper;
import com.dwl.dao.code_analysis.mapper.GitCommitMapper;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.aggregate.GitCommit;
import com.dwl.model.domain.code_analysis.entity.AffectedScope;
import com.dwl.model.domain.code_analysis.entity.ChangeAnalysisCommit;
import com.dwl.service.code_analysis.application.assembler.ChangeAnalysisVoAssembler;
import com.dwl.service.code_analysis.application.query.ChangeAnalysisDetailQuery;
import com.dwl.service.code_analysis.application.vo.scope.AffectedScopeVO;
import com.dwl.service.code_analysis.application.vo.analysis.ChangeAnalysisDetailVO;
import com.dwl.service.code_analysis.application.vo.git.GitCommitVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 变更分析详情查询处理器
 * <p>
 * CQRS 读操作处理器，一次组装分析主体、影响范围、关联提交与分析结果完整性字段
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChangeAnalysisDetailQueryHandler {

    /** 协作依赖：{@link ChangeAnalysisMapper} */
    private final ChangeAnalysisMapper changeAnalysisMapper;
    /** 协作依赖：{@link AffectedScopeMapper} */
    private final AffectedScopeMapper affectedScopeMapper;
    /** 协作依赖：{@link ChangeAnalysisCommitMapper} */
    private final ChangeAnalysisCommitMapper changeAnalysisCommitMapper;
    /** 协作依赖：{@link GitCommitMapper} */
    private final GitCommitMapper gitCommitMapper;

    /**
     * 处理变更分析详情查询
     *
     * @param query 变更分析详情查询
     * @return 变更分析详情 VO
     */
    public ChangeAnalysisDetailVO handle(ChangeAnalysisDetailQuery query) {
        ChangeAnalysis changeAnalysis = changeAnalysisMapper.selectById(query.getAnalysisId());
        if (Objects.isNull(changeAnalysis)) {
            throw new BusinessException(ErrorCode.CHANGE_ANALYSIS_NOT_FOUND);
        }

        List<AffectedScopeVO> scopes = affectedScopeMapper.selectList(
                        new LambdaQueryWrapper<AffectedScope>()
                                .eq(AffectedScope::getAnalysisId, changeAnalysis.getId())
                                .orderByAsc(AffectedScope::getId))
                .stream()
                .map(ChangeAnalysisVoAssembler::toScopeVO)
                .collect(Collectors.toList());

        List<GitCommitVO> commits = loadCommits(changeAnalysis.getId());

        ChangeAnalysisDetailVO.ChangeAnalysisDetailVOBuilder detail = ChangeAnalysisDetailVO.builder()
                .analysis(ChangeAnalysisVoAssembler.toAnalysisVO(changeAnalysis))
                .scopes(scopes)
                .commits(commits);
        ChangeAnalysisVoAssembler.attachCompleteness(detail, changeAnalysis);
        return detail.build();
    }

    /**
     * 查询分析关联的提交记录
     *
     * @param analysisId 分析 ID
     * @return 提交记录 VO 列表
     */
    private List<GitCommitVO> loadCommits(Long analysisId) {
        List<ChangeAnalysisCommit> relations = changeAnalysisCommitMapper.selectList(
                new LambdaQueryWrapper<ChangeAnalysisCommit>()
                        .eq(ChangeAnalysisCommit::getAnalysisId, analysisId)
                        .orderByAsc(ChangeAnalysisCommit::getId));
        if (relations.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> commitIds = relations.stream()
                .map(ChangeAnalysisCommit::getCommitId)
                .collect(Collectors.toList());
        Map<Long, GitCommit> commitMap = gitCommitMapper.selectList(
                        new LambdaQueryWrapper<GitCommit>().in(GitCommit::getId, commitIds))
                .stream()
                .collect(Collectors.toMap(GitCommit::getId, Function.identity()));

        return relations.stream()
                .map(relation -> commitMap.get(relation.getCommitId()))
                .filter(Objects::nonNull)
                .map(ChangeAnalysisVoAssembler::toCommitVO)
                .collect(Collectors.toList());
    }
}
