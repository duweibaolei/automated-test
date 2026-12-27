package com.dwl.dao.test_management.infrastructure.acl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.dwl.common.enums.testmanagement.AffectedType;
import com.dwl.common.enums.testmanagement.HandlingStatus;
import com.dwl.dao.code_analysis.mapper.AffectedScopeMapper;
import com.dwl.dao.test_management.mapper.testcase.TestCaseMapper;
import com.dwl.dao.test_management.mapper.testcase.analysis.CaseAnalysisRelationMapper;
import com.dwl.dao.test_management.mapper.testcase.scope.CaseScopeRelationMapper;
import com.dwl.model.domain.code_analysis.entity.AffectedScope;
import com.dwl.model.domain.code_analysis.policy.CaseSelectionPolicy;
import com.dwl.model.domain.code_analysis.port.AffectedCaseSelectionPort;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.entity.CaseAnalysisRelation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 受影响用例圈选 ACL
 * <p>
 * 实现代码分析域定义的 AffectedCaseSelectionPort：读取已落库的影响范围与用例路径规则，
 * 调用模型层 CaseSelectionPolicy 生成圈选计划，幂等写入 case_analysis_relation。
 * 规则本身全部在模型层，本类只负责跨域读写与事务边界。
 *
 * @Author ByDWL
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class AffectedCaseSelectionAcl implements AffectedCaseSelectionPort {

    private final AffectedScopeMapper affectedScopeMapper;
    private final CaseScopeRelationMapper caseScopeRelationMapper;
    private final CaseAnalysisRelationMapper caseAnalysisRelationMapper;
    private final TestCaseMapper testCaseMapper;

    /**
     * 圈选分析下的受影响用例并落关联
     * <p>
     * 先按（case_id，analysis_id）排除已有关联，再逐条插入；
     * 并发重复投递由 uk_case_analysis 唯一键兜底，INSERT IGNORE 静默跳过冲突
     *
     * @param analysisId 分析 ID
     * @return 本次新增的关联数量
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int selectAffectedCases(Long analysisId) {
        if (Objects.isNull(analysisId)) {
            return 0;
        }

        List<CaseSelectionPolicy.ScopeView> scopeViews = affectedScopeMapper.selectList(
                        new LambdaQueryWrapper<AffectedScope>()
                                .eq(AffectedScope::getAnalysisId, analysisId))
                .stream()
                .map(scope -> new CaseSelectionPolicy.ScopeView(scope.getScopeType(),
                        scope.getScopePath(), scope.getImpactKind(), scope.getChangeType(),
                        scope.getSelectedForRegression()))
                .collect(Collectors.toList());
        if (scopeViews.isEmpty()) {
            log.info("受影响用例圈选已跳过：没有影响范围，analysisId={}", analysisId);
            return 0;
        }

        List<CaseSelectionPolicy.RuleView> ruleViews = caseScopeRelationMapper
                .selectList(new LambdaQueryWrapper<>())
                .stream()
                .map(rule -> new CaseSelectionPolicy.RuleView(rule.getCaseId(),
                        rule.getScopeType(), rule.getScopePathPattern()))
                .collect(Collectors.toList());
        if (ruleViews.isEmpty()) {
            log.info("受影响用例圈选已跳过：没有用例范围规则，analysisId={}", analysisId);
            return 0;
        }

        // 过滤规则中指向已删除或不存在用例的悬空 case_id，避免先写关联再在创建任务时失败
        ruleViews = filterDanglingRules(ruleViews, analysisId);
        if (ruleViews.isEmpty()) {
            log.info("受影响用例圈选已跳过：所有规则均为悬空规则，analysisId={}", analysisId);
            return 0;
        }

        Set<Long> existingCaseIds = caseAnalysisRelationMapper.selectList(
                        new LambdaQueryWrapper<CaseAnalysisRelation>()
                                .eq(CaseAnalysisRelation::getAnalysisId, analysisId))
                .stream()
                .map(CaseAnalysisRelation::getCaseId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        List<CaseSelectionPolicy.SelectionItem> plan =
                CaseSelectionPolicy.plan(analysisId, scopeViews, ruleViews, existingCaseIds);

        int inserted = 0;
        for (CaseSelectionPolicy.SelectionItem item : plan) {
            if (insertRelation(item)) {
                inserted++;
            }
        }
        log.info("受影响用例圈选完成：analysisId={}，scopes={}，rules={}，"
                        + "existingCases={}，inserted={}",
                analysisId, scopeViews.size(), ruleViews.size(), existingCaseIds.size(), inserted);
        return inserted;
    }

    /**
     * 按当前选中的影响范围重算用例关联
     * <p>
     * 人工增删或覆盖后调用：不再命中任何选中范围的用例关联物理删除，新命中的用例补写；人工处理状态随关联一并删除，这是 D-17 确认的口径。
     *
     * @param analysisId 分析 ID
     * @return 本次新增的关联数量
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int recomputeAffectedCases(Long analysisId) {
        if (Objects.isNull(analysisId)) {
            return 0;
        }

        List<CaseSelectionPolicy.ScopeView> scopeViews = affectedScopeMapper.selectList(
                        new LambdaQueryWrapper<AffectedScope>()
                                .eq(AffectedScope::getAnalysisId, analysisId))
                .stream()
                .map(scope -> new CaseSelectionPolicy.ScopeView(scope.getScopeType(),
                        scope.getScopePath(), scope.getImpactKind(), scope.getChangeType(),
                        scope.getSelectedForRegression()))
                .collect(Collectors.toList());

        List<CaseSelectionPolicy.RuleView> ruleViews = caseScopeRelationMapper
                .selectList(new LambdaQueryWrapper<>())
                .stream()
                .map(rule -> new CaseSelectionPolicy.RuleView(rule.getCaseId(),
                        rule.getScopeType(), rule.getScopePathPattern()))
                .collect(Collectors.toList());
        if (!ruleViews.isEmpty()) {
            ruleViews = filterDanglingRules(ruleViews, analysisId);
        }

        List<CaseSelectionPolicy.SelectionItem> plan =
                CaseSelectionPolicy.plan(analysisId, scopeViews, ruleViews, Set.of());
        Set<Long> desiredCaseIds = plan.stream()
                .map(CaseSelectionPolicy.SelectionItem::caseId)
                .collect(Collectors.toSet());

        List<CaseAnalysisRelation> existingRelations = caseAnalysisRelationMapper.selectList(
                new LambdaQueryWrapper<CaseAnalysisRelation>()
                        .eq(CaseAnalysisRelation::getAnalysisId, analysisId));
        int removed = 0;
        for (CaseAnalysisRelation relation : existingRelations) {
            if (!desiredCaseIds.contains(relation.getCaseId())) {
                caseAnalysisRelationMapper.deleteById(relation.getId());
                removed++;
            }
        }

        Set<Long> remainingCaseIds = existingRelations.stream()
                .map(CaseAnalysisRelation::getCaseId)
                .filter(desiredCaseIds::contains)
                .collect(Collectors.toSet());
        int inserted = 0;
        for (CaseSelectionPolicy.SelectionItem item : plan) {
            if (remainingCaseIds.contains(item.caseId())) {
                continue;
            }
            if (insertRelation(item)) {
                inserted++;
            }
        }
        log.info("受影响用例重算完成：analysisId={}，desired={}，removed={}，inserted={}",
                analysisId, desiredCaseIds.size(), removed, inserted);
        return inserted;
    }

    /**
     * 幂等写入一条用例关联
     * <p>
     * 用 INSERT IGNORE 在同一事务内幂等插入：并发重复投递撞 uk_case_analysis 唯一键时
     * 静默跳过（返回 0），不抛唯一键异常；方法本身在外层事务内执行，
     * 不再额外借独立事务连接，避免并发时占满连接池
     *
     * @param item 圈选计划中的一条关联
     * @return 实际插入返回 true，唯一键冲突跳过返回 false
     */
    private boolean insertRelation(CaseSelectionPolicy.SelectionItem item) {
        CaseAnalysisRelation relation = CaseAnalysisRelation.create(item.caseId(), item.analysisId(),
                item.affectedType(), HandlingStatus.PENDING.getCode());
        relation.setId(IdWorker.getId());
        int inserted = caseAnalysisRelationMapper.insertIgnore(relation);
        if (inserted == 0) {
            log.info("受影响用例关联已存在，跳过：analysisId={}，caseId={}",
                    item.analysisId(), item.caseId());
            return false;
        }
        return true;
    }

    /**
     * 过滤指向不存在用例的规则
     * <p>
     * 按规则中的 case_id 一次查询 test_case，只保留仍存在的用例；悬空规则逐条告警，便于维护入口后续清理。
     *
     * @param ruleViews  原始规则
     * @param analysisId 分析 ID
     * @return 过滤后的规则
     */
    private List<CaseSelectionPolicy.RuleView> filterDanglingRules(
            List<CaseSelectionPolicy.RuleView> ruleViews, Long analysisId) {
        Set<Long> ruleCaseIds = ruleViews.stream()
                .map(CaseSelectionPolicy.RuleView::caseId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (ruleCaseIds.isEmpty()) {
            return ruleViews;
        }
        Set<Long> existingCaseIds = testCaseMapper.selectList(
                        new LambdaQueryWrapper<TestCase>().in(TestCase::getId, ruleCaseIds))
                .stream()
                .map(TestCase::getId)
                .collect(Collectors.toSet());
        List<CaseSelectionPolicy.RuleView> validRules = ruleViews.stream()
                .filter(rule -> Objects.nonNull(rule.caseId()) && existingCaseIds.contains(rule.caseId()))
                .toList();
        if (validRules.size() < ruleViews.size()) {
            log.warn("已跳过悬空的用例范围规则：analysisId={}，total={}，valid={}，dangling={}",
                    analysisId, ruleViews.size(), validRules.size(),
                    ruleViews.size() - validRules.size());
        }
        return validRules;
    }

    /**
     * 查询分析下已落关联的用例 ID
     *
     * @param analysisId 分析 ID
     * @return 去重后的用例 ID 列表
     */
    @Override
    public List<Long> findSelectedCaseIds(Long analysisId) {
        if (Objects.isNull(analysisId)) {
            return List.of();
        }
        return caseAnalysisRelationMapper.selectList(new LambdaQueryWrapper<CaseAnalysisRelation>()
                        .eq(CaseAnalysisRelation::getAnalysisId, analysisId))
                .stream()
                .map(CaseAnalysisRelation::getCaseId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    /**
     * 把本次分析自动生成的用例补写为受影响关联
     * <p>
     * 以新增影响、待处理状态幂等写入，已有任何关联的用例由唯一键跳过
     *
     * @param analysisId 分析 ID
     * @param caseIds    自动生成的用例 ID 列表
     * @return 本次新增的关联数量
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int linkGeneratedCases(Long analysisId, List<Long> caseIds) {
        if (Objects.isNull(analysisId) || Objects.isNull(caseIds) || caseIds.isEmpty()) {
            return 0;
        }
        Set<Long> distinctCaseIds = caseIds.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (distinctCaseIds.isEmpty()) {
            return 0;
        }
        int inserted = 0;
        for (Long caseId : distinctCaseIds) {
            CaseAnalysisRelation relation = CaseAnalysisRelation.create(caseId, analysisId,
                    AffectedType.ADDED.getCode(), HandlingStatus.PENDING.getCode());
            relation.setId(IdWorker.getId());
            if (caseAnalysisRelationMapper.insertIgnore(relation) > 0) {
                inserted++;
            }
        }
        log.info("自动生成用例已关联分析：analysisId={}，cases={}，inserted={}",
                analysisId, distinctCaseIds.size(), inserted);
        return inserted;
    }
}