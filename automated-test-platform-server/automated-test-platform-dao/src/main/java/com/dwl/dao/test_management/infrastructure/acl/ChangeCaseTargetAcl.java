package com.dwl.dao.test_management.infrastructure.acl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.testmanagement.ScopeType;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.code_analysis.mapper.AffectedScopeMapper;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisMapper;
import com.dwl.dao.test_management.mapper.testcase.TestCaseMapper;
import com.dwl.dao.test_management.mapper.testcase.scope.CaseScopeRelationMapper;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.entity.AffectedScope;
import com.dwl.model.domain.code_analysis.policy.CaseSelectionPolicy;
import com.dwl.model.domain.code_analysis.port.ChangeCaseTarget;
import com.dwl.model.domain.code_analysis.port.ChangeCaseTargetQueryPort;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.entity.CaseScopeRelation;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;

import static com.dwl.common.constant.common.ScopeConstant.PATH_WILDCARD;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.*;
import static com.dwl.common.util.text.TextUtils.firstNonBlankTrimmed;

/**
 * 自动生成用例目标查询 ACL
 * <p>
 * 实现代码分析域定义的 ChangeCaseTargetQueryPort：复用受影响用例圈选结果，读取受影响用例自身声明的 frontend_page 范围作为页面目标；页面解析不到（无声明、通配模式、模块缺失）直接跳过，不伪造 URL。
 *
 * @Author ByDWL
 */
@Schema(description = """
        自动生成用例目标查询 ACL
        
        实现代码分析域定义的 ChangeCaseTargetQueryPort：复用受影响用例圈选结果，读取受影响用例自身声明的 frontend_page 范围作为页面目标；页面解析不到（无声明、通配模式、模块缺失）直接跳过，不伪造 URL。
        """)
@Slf4j
@Repository
@RequiredArgsConstructor
public class ChangeCaseTargetAcl implements ChangeCaseTargetQueryPort {

    private final ChangeAnalysisMapper changeAnalysisMapper;
    private final AffectedScopeMapper affectedScopeMapper;
    private final CaseScopeRelationMapper caseScopeRelationMapper;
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

        List<CaseScopeRelation> rules = caseScopeRelationMapper.selectList(
                new LambdaQueryWrapper<>());
        if (rules.isEmpty()) {
            log.info("用例生成目标解析已跳过：没有用例范围规则，analysisId={}", analysisId);
            return List.of();
        }
        List<CaseSelectionPolicy.RuleView> ruleViews = rules.stream()
                .map(rule -> new CaseSelectionPolicy.RuleView(rule.getCaseId(),
                        rule.getScopeType(), rule.getScopePathPattern()))
                .toList();

        List<CaseSelectionPolicy.SelectionItem> plan =
                CaseSelectionPolicy.plan(analysisId, scopeViews, ruleViews, Set.of());
        if (plan.isEmpty()) {
            log.info("用例生成目标解析已跳过：没有受影响用例，analysisId={}", analysisId);
            return List.of();
        }

        Set<Long> selectedCaseIds = plan.stream()
                .map(CaseSelectionPolicy.SelectionItem::caseId)
                .collect(Collectors.toSet());
        Map<Long, TestCase> casesById = testCaseMapper.selectByIds(selectedCaseIds).stream()
                .collect(Collectors.toMap(TestCase::getId, testCase -> testCase, (left, right) -> left));
        Map<Long, List<String>> pagesByCase = groupFrontendPages(rules, selectedCaseIds);

        List<String> changedPaths = collectChangedPaths(scopeViews);
        String enrichedRequirement = appendChangedPaths(requirement, changedPaths);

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
                if (!seenPages.add(pageUrl)) {
                    continue;
                }
                targets.add(new ChangeCaseTarget(pageUrl, PAGE_DESCRIPTION_PREFIX + pageUrl,
                        moduleName, enrichedRequirement, changedPaths));
            }
        }
        log.info("用例生成目标解析完成：analysisId={}，scopes={}，cases={}，targets={}",
                analysisId, scopes.size(), plan.size(), targets.size());
        return targets;
    }

    /**
     * 按用例归集 frontend_page 页面模式
     * <p>
     * 只保留圈选用例声明的页面模式，保持规则读取顺序，便于按用例顺序去重。
     *
     * @param rules           全部用例范围规则
     * @param selectedCaseIds 圈选用例 ID
     * @return 用例 ID 到页面模式列表
     */
    private Map<Long, List<String>> groupFrontendPages(List<CaseScopeRelation> rules,
                                                       Set<Long> selectedCaseIds) {
        Map<Long, List<String>> pagesByCase = new LinkedHashMap<>();
        for (CaseScopeRelation rule : rules) {
            if (Objects.isNull(rule) || Objects.isNull(rule.getCaseId())
                    || !selectedCaseIds.contains(rule.getCaseId())
                    || !ScopeType.FRONTEND_PAGE.getCode().equalsIgnoreCase(rule.getScopeType())) {
                continue;
            }
            pagesByCase.computeIfAbsent(rule.getCaseId(), key -> new ArrayList<>())
                    .add(rule.getScopePathPattern());
        }
        return pagesByCase;
    }

    /**
     * 收集可圈选影响范围的变更路径
     *
     * @param scopeViews 影响范围视图
     * @return 去重保序且不超过上限的路径
     */
    private List<String> collectChangedPaths(List<CaseSelectionPolicy.ScopeView> scopeViews) {
        List<String> paths = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (CaseSelectionPolicy.ScopeView scope : scopeViews) {
            if (CaseSelectionPolicy.selectable(scope) || StringUtils.isNullOrEmpty(scope.scopePath())) {
                continue;
            }
            String path = scope.scopePath().trim();
            if (seen.add(path) && paths.size() < MAX_CHANGED_PATHS) {
                paths.add(path);
            }
        }
        return paths;
    }

    /**
     * 把变更路径拼进生成需求
     *
     * @param requirement  原始需求
     * @param changedPaths 变更路径
     * @return 拼入变更路径的需求
     */
    private String appendChangedPaths(String requirement, List<String> changedPaths) {
        if (changedPaths.isEmpty()) {
            return requirement;
        }
        return requirement + CHANGED_PATH_HEADER + String.join(CHANGED_PATH_SEPARATOR, changedPaths);
    }

}
