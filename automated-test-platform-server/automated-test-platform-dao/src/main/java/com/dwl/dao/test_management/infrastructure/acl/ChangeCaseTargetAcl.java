package com.dwl.dao.test_management.infrastructure.acl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.code_analysis.mapper.AffectedScopeMapper;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisMapper;
import com.dwl.dao.test_management.infrastructure.acl.support.ChangeCaseTargetSupport;
import com.dwl.dao.test_management.mapper.testcase.TestCaseMapper;
import com.dwl.dao.test_management.mapper.testcase.scope.CaseScopeRelationMapper;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.entity.AffectedScope;
import com.dwl.model.domain.code_analysis.policy.CaseSelectionPolicy;
import com.dwl.model.domain.code_analysis.port.ChangeCaseTarget;
import com.dwl.model.domain.code_analysis.port.ChangeCaseTargetQueryPort;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.entity.CaseScopeRelation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;

import static com.dwl.common.constant.common.ScopeConstant.PATH_WILDCARD;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.PAGE_DESCRIPTION_PREFIX;
import static com.dwl.common.util.text.TextUtils.firstNonBlankTrimmed;

/**
 * 自动生成用例目标查询 ACL
 * <p>
 * 实现代码分析域定义的 ChangeCaseTargetQueryPort：优先复用受影响用例圈选结果，
 * 读取受影响用例自身声明的 frontend_page 范围作为页面目标；未配置范围规则或圈选不到用例时，
 * 直接采用代码分析阶段解析出的 frontend_page 前端路由路径兜底，仍解析不到页面时跳过，不伪造 URL。
 *
 * @Author ByDWL
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class ChangeCaseTargetAcl implements ChangeCaseTargetQueryPort {

    /** 协作依赖：{@link ChangeAnalysisMapper} */
    private final ChangeAnalysisMapper changeAnalysisMapper;
    /** 协作依赖：{@link AffectedScopeMapper} */
    private final AffectedScopeMapper affectedScopeMapper;
    /** 协作依赖：{@link CaseScopeRelationMapper} */
    private final CaseScopeRelationMapper caseScopeRelationMapper;
    /** 协作依赖：{@link TestCaseMapper} */
    private final TestCaseMapper testCaseMapper;

    /**
     * 解析自动生成用例的页面目标
     *
     * @param analysisId 分析 ID
     * @return 去重后的页面目标
     */
    @Override
    public List<ChangeCaseTarget> resolveTargets(Long analysisId) {
        if (Objects.isNull(analysisId)) {
            return List.of();
        }
        ChangeAnalysis analysis = changeAnalysisMapper.selectById(analysisId);
        if (Objects.isNull(analysis)) {
            log.info("用例生成目标解析已跳过：分析不存在，analysisId={}", analysisId);
            return List.of();
        }
        String requirement = firstNonBlankTrimmed(analysis.getAiTestSuggestion(), analysis.getAiSummary());
        if (Objects.isNull(requirement)) {
            log.info("用例生成目标解析已跳过：缺少生成需求，analysisId={}", analysisId);
            return List.of();
        }
        List<AffectedScope> scopes = affectedScopeMapper.selectList(
                new LambdaQueryWrapper<AffectedScope>()
                        .eq(AffectedScope::getAnalysisId, analysisId));
        if (scopes.isEmpty()) {
            log.info("用例生成目标解析已跳过：没有受影响范围，analysisId={}", analysisId);
            return List.of();
        }
        List<CaseSelectionPolicy.ScopeView> scopeViews = scopes.stream()
                .map(scope -> new CaseSelectionPolicy.ScopeView(scope.getScopeType(),
                        scope.getScopePath(), scope.getImpactKind(), scope.getChangeType(),
                        scope.getSelectedForRegression()))
                .toList();
        List<String> changedPaths = ChangeCaseTargetSupport.collectChangedPaths(scopeViews);
        String enrichedRequirement = ChangeCaseTargetSupport.buildGenerationRequirement(
                analysis, requirement, changedPaths);
        List<ChangeCaseTarget> targets = resolveFromRules(analysisId, scopeViews, enrichedRequirement,
                changedPaths);
        if (targets.isEmpty()) {
            targets = resolveFromRouteScopes(analysisId, scopes, enrichedRequirement, changedPaths);
        }
        return targets;
    }

    /**
     * 按用例声明的覆盖范围与圈选计划解析页面目标
     *
     * @param analysisId          分析 ID
     * @param scopeViews          影响范围视图
     * @param enrichedRequirement 已拼入变更路径的生成需求
     * @param changedPaths        受影响变更路径
     * @return 页面目标，无可圈选用例时为空
     */
    private List<ChangeCaseTarget> resolveFromRules(
            Long analysisId, List<CaseSelectionPolicy.ScopeView> scopeViews,
            String enrichedRequirement, List<String> changedPaths) {
        List<CaseScopeRelation> rules = caseScopeRelationMapper.selectList(new LambdaQueryWrapper<>());
        if (rules.isEmpty()) {
            log.info("用例生成目标解析：没有用例范围规则，改用受影响前端路由兜底，analysisId={}", analysisId);
            return List.of();
        }
        List<CaseSelectionPolicy.RuleView> ruleViews = rules.stream()
                .map(rule -> new CaseSelectionPolicy.RuleView(rule.getCaseId(),
                        rule.getScopeType(), rule.getScopePathPattern()))
                .toList();
        List<CaseSelectionPolicy.SelectionItem> plan =
                CaseSelectionPolicy.plan(analysisId, scopeViews, ruleViews, Set.of());
        if (plan.isEmpty()) {
            log.info("用例生成目标解析：没有受影响用例，改用受影响前端路由兜底，analysisId={}", analysisId);
            return List.of();
        }
        Set<Long> selectedCaseIds = plan.stream()
                .map(CaseSelectionPolicy.SelectionItem::caseId)
                .collect(Collectors.toSet());
        Map<Long, TestCase> casesById = testCaseMapper.selectByIds(selectedCaseIds).stream()
                .collect(Collectors.toMap(TestCase::getId, testCase -> testCase, (left, right) -> left));
        Map<Long, List<String>> pagesByCase =
                ChangeCaseTargetSupport.groupFrontendPages(rules, selectedCaseIds);
        List<ChangeCaseTarget> targets = new ArrayList<>();
        Set<String> seenPages = new HashSet<>();
        for (CaseSelectionPolicy.SelectionItem item : plan) {
            TestCase testCase = casesById.get(item.caseId());
            if (Objects.isNull(testCase) || StringUtils.isNullOrEmpty(testCase.getModuleName())) {
                continue;
            }
            String moduleName = testCase.getModuleName().trim();
            for (String pattern : pagesByCase.getOrDefault(item.caseId(), List.of())) {
                String pageUrl = Objects.isNull(pattern) ? null : pattern.trim();
                if (StringUtils.isNullOrEmpty(pageUrl) || pageUrl.contains(PATH_WILDCARD)) {
                    continue;
                }
                if (seenPages.add(pageUrl)) {
                    targets.add(new ChangeCaseTarget(pageUrl, PAGE_DESCRIPTION_PREFIX + pageUrl,
                            moduleName, enrichedRequirement, changedPaths));
                }
            }
        }
        log.info("用例生成目标解析完成：analysisId={}，scopes={}，cases={}，targets={}",
                analysisId, scopeViews.size(), plan.size(), targets.size());
        return targets;
    }

    /**
     * 以受影响前端页面范围中已解析出的路由路径兜底生成页面目标
     *
     * @param analysisId          分析 ID
     * @param scopes              影响范围列表
     * @param enrichedRequirement 已拼入变更路径的生成需求
     * @param changedPaths        受影响变更路径
     * @return 页面目标列表
     */
    private List<ChangeCaseTarget> resolveFromRouteScopes(
            Long analysisId, List<AffectedScope> scopes,
            String enrichedRequirement, List<String> changedPaths) {
        List<ChangeCaseTarget> targets = new ArrayList<>();
        Set<String> seenPages = new HashSet<>();
        for (AffectedScope scope : scopes) {
            if (!ChangeCaseTargetSupport.isRoutePageScope(scope)) {
                continue;
            }
            String routePath = scope.getScopePath().trim();
            if (!seenPages.add(routePath)) {
                continue;
            }
            targets.add(new ChangeCaseTarget(routePath, PAGE_DESCRIPTION_PREFIX + routePath,
                    ChangeCaseTargetSupport.resolveRouteModuleName(scope, routePath),
                    enrichedRequirement, changedPaths));
        }
        log.info("用例生成目标解析完成（前端路由兜底）：analysisId={}，scopes={}，targets={}",
                analysisId, scopes.size(), targets.size());
        return targets;
    }
}