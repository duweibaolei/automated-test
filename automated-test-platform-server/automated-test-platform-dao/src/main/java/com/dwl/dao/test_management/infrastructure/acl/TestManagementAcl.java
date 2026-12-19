package com.dwl.dao.test_management.infrastructure.acl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.testmanagement.AffectedType;
import com.dwl.common.enums.testmanagement.HandlingStatus;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.test_management.mapper.testcase.TestCaseMapper;
import com.dwl.dao.test_management.mapper.testcase.analysis.CaseAnalysisRelationMapper;
import com.dwl.model.domain.code_analysis.port.AffectedCaseQueryPort;
import com.dwl.model.domain.code_analysis.port.AffectedCaseRecord;
import com.dwl.model.domain.code_analysis.port.AffectedCaseStatistics;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.entity.CaseAnalysisRelation;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 测试管理域 ACL
 * <p>
 * 实现代码分析域定义的 AffectedCaseQueryPort，在本域内读取用例与分析关联及用例信息，对外只暴露代码分析域的读模型，避免应用层跨域直接依赖测试管理域 Mapper。
 *
 * @Author ByDWL
 */
@Schema(description = """
        测试管理域 ACL
        
        实现代码分析域定义的 AffectedCaseQueryPort，在本域内读取用例与分析关联及用例信息，对外只暴露代码分析域的读模型，避免应用层跨域直接依赖测试管理域 Mapper。
        """)
@Slf4j
@Repository
@RequiredArgsConstructor
public class TestManagementAcl implements AffectedCaseQueryPort {

    private final CaseAnalysisRelationMapper caseAnalysisRelationMapper;
    private final TestCaseMapper testCaseMapper;

    /**
     * 按分析 ID 批量统计受影响用例
     *
     * @param analysisIds 分析 ID 列表
     * @return 分析 ID 到用例统计的映射
     */
    @Override
    public Map<Long, AffectedCaseStatistics> countByAnalysisIds(List<Long> analysisIds) {
        if (Objects.isNull(analysisIds) || analysisIds.isEmpty()) {
            return Map.of();
        }

        List<CaseAnalysisRelation> relations = caseAnalysisRelationMapper.selectList(
                new LambdaQueryWrapper<CaseAnalysisRelation>()
                        .in(CaseAnalysisRelation::getAnalysisId, analysisIds));

        Map<Long, AffectedCaseStatistics> statisticsByAnalysis = new HashMap<>();
        for (CaseAnalysisRelation relation : relations) {
            AffectedCaseStatistics statistics = statisticsByAnalysis.computeIfAbsent(
                    relation.getAnalysisId(), key -> AffectedCaseStatistics.builder().build());
            statistics.setTotal(statistics.getTotal() + 1);

            String handlingStatus = relation.getHandlingStatus();
            if (!StringUtils.isNotNull(handlingStatus)
                    || HandlingStatus.PENDING.getCode().equals(handlingStatus)) {
                statistics.setPending(statistics.getPending() + 1);
            }
            if (AffectedType.MODIFIED.getCode().equals(relation.getAffectedType())) {
                statistics.setNeedUpdate(statistics.getNeedUpdate() + 1);
            }
            if (AffectedType.ADDED.getCode().equals(relation.getAffectedType())) {
                statistics.setNeedNew(statistics.getNeedNew() + 1);
            }
        }
        return statisticsByAnalysis;
    }

    /**
     * 查询分析下的受影响用例记录
     *
     * @param analysisId     分析 ID
     * @param affectedType   影响类型，可为空
     * @param handlingStatus 处理状态，可为空
     * @return 受影响用例记录列表
     */
    @Override
    public List<AffectedCaseRecord> findAffectedCases(Long analysisId, String affectedType,
                                                      String handlingStatus) {
        List<CaseAnalysisRelation> relations = caseAnalysisRelationMapper.selectList(
                new LambdaQueryWrapper<CaseAnalysisRelation>()
                        .eq(CaseAnalysisRelation::getAnalysisId, analysisId)
                        .eq(StringUtils.isNotNull(affectedType),
                                CaseAnalysisRelation::getAffectedType, affectedType)
                        .eq(StringUtils.isNotNull(handlingStatus),
                                CaseAnalysisRelation::getHandlingStatus, handlingStatus)
                        .orderByAsc(CaseAnalysisRelation::getId));
        if (relations.isEmpty()) {
            return List.of();
        }

        List<Long> caseIds = relations.stream()
                .map(CaseAnalysisRelation::getCaseId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, TestCase> caseById = testCaseMapper.selectList(
                        new LambdaQueryWrapper<TestCase>().in(TestCase::getId, caseIds))
                .stream()
                .collect(Collectors.toMap(TestCase::getId, Function.identity()));

        List<AffectedCaseRecord> records = new ArrayList<>();
        for (CaseAnalysisRelation relation : relations) {
            TestCase testCase = caseById.get(relation.getCaseId());
            if (Objects.isNull(testCase)) {
                continue;
            }
            records.add(BeanCopyUtils.copy(relation, AffectedCaseRecord.class, (source, target) -> {
                target.setRelationId(source.getId());
                target.setCaseId(testCase.getId());
                target.setCaseNo(testCase.getCaseNo());
                target.setCaseName(testCase.getCaseName());
                target.setModuleName(testCase.getModuleName());
                target.setPriority(testCase.getPriority());
                target.setCaseStatus(testCase.getStatus());
                target.setCaseSource(testCase.getSource());
                target.setAutomationStatus(testCase.getAutomationStatus());
            }));
        }
        return records;
    }
}
