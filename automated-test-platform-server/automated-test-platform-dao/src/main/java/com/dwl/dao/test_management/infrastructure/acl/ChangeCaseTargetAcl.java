package com.dwl.dao.test_management.infrastructure.acl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.code_analysis.impact.ImpactKind;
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
        List<String> changedPaths = collectChangedPaths(scopeViews);
        String enrichedRequirement = buildGenerationRequirement(analysis, requirement, changedPaths);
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
        Map<Long, List<String>> pagesByCase = groupFrontendPages(rules, selectedCaseIds);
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
            if (!isRoutePageScope(scope)) {
                continue;
            }
            String routePath = scope.getScopePath().trim();
            if (!seenPages.add(routePath)) {
                continue;
            }
            targets.add(new ChangeCaseTarget(routePath, PAGE_DESCRIPTION_PREFIX + routePath,
                    resolveRouteModuleName(scope, routePath), enrichedRequirement, changedPaths));
        }
        log.info("用例生成目标解析完成（前端路由兜底）：analysisId={}，scopes={}，targets={}",
                analysisId, scopes.size(), targets.size());
        return targets;
    }

    /**
     * 判断影响范围是否为可用于生成用例的前端页面路由
     * 只接受已入选回归、非符号级、已回填为路由路径（以 / 开头且不含通配符）的前端页面范围。
     *
     * @param scope 影响范围
     * @return true 表示可作为页面目标
     */
    private boolean isRoutePageScope(AffectedScope scope) {
        if (Objects.isNull(scope) || !ScopeType.FRONTEND_PAGE.getCode()
                .equalsIgnoreCase(scope.getScopeType())) {
            return false;
        }
        CaseSelectionPolicy.ScopeView view = new CaseSelectionPolicy.ScopeView(scope.getScopeType(),
                scope.getScopePath(), scope.getImpactKind(), scope.getChangeType(),
                scope.getSelectedForRegression());
        if (!CaseSelectionPolicy.selectable(view) || StringUtils.isNullOrEmpty(scope.getScopePath())) {
            return false;
        }
        String path = scope.getScopePath().trim();
        return path.startsWith("/") && !path.contains(PATH_WILDCARD);
    }

    /**
     * 解析前端路由页面的归属模块
     * 优先取路由末段，其次取范围名称去掉 .vue 后缀，仍为空时使用默认模块名。
     *
     * @param scope     影响范围
     * @param routePath 路由路径
     * @return 归属模块名
     */
    private String resolveRouteModuleName(AffectedScope scope, String routePath) {
        int slash = routePath.lastIndexOf('/');
        String moduleName = slash >= 0 && slash + 1 < routePath.length()
                ? routePath.substring(slash + 1) : "";
        if (StringUtils.isNullOrEmpty(moduleName) && !StringUtils.isNullOrEmpty(scope.getScopeName())) {
            String scopeName = scope.getScopeName().trim();
            moduleName = scopeName.endsWith(".vue")
                    ? scopeName.substring(0, scopeName.length() - 4) : scopeName;
        }
        if (StringUtils.isNullOrEmpty(moduleName)) {
            moduleName = CHANGE_CASE_DEFAULT_MODULE_NAME;
        }
        return moduleName.length() > CHANGE_CASE_MODULE_NAME_MAX_LENGTH
                ? moduleName.substring(0, CHANGE_CASE_MODULE_NAME_MAX_LENGTH) : moduleName;
    }

    /**
     * 按用例归集 frontend_page 页面模式
     * 只保留圈选用例声明的页面模式，保持规则读取顺序，便于按用例顺序去重。
     *
     * @param rules           全部用例范围规则
     * @param selectedCaseIds 圈选用例 ID
     * @return 用例 ID 到页面模式列表
     */
    private Map<Long, List<String>> groupFrontendPages(
            List<CaseScopeRelation> rules, Set<Long> selectedCaseIds) {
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
     * 收集变更文件条目的相对源码路径，排除已回填为以 / 开头的路由路径与非变更文件条目。
     *
     * @param scopeViews 影响范围视图
     * @return 去重保序且不超过上限的源码路径
     */
    private List<String> collectChangedPaths(List<CaseSelectionPolicy.ScopeView> scopeViews) {
        List<String> paths = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (CaseSelectionPolicy.ScopeView scope : scopeViews) {
            if (!ImpactKind.CHANGED_FILE.getCode().equals(scope.impactKind())
                    || StringUtils.isNullOrEmpty(scope.scopePath())) {
                continue;
            }
            String path = scope.scopePath().trim();
            if (path.startsWith("/")) {
                continue;
            }
            if (seen.add(path) && paths.size() < MAX_CHANGED_PATHS) {
                paths.add(path);
            }
        }
        return paths;
    }

    /**
     * 构造包含触发场景、变更路径与覆盖要求的生成需求
     *
     * @param analysis     变更分析
     * @param requirement  原始需求
     * @param changedPaths 变更路径
     * @return 增强后的生成需求
     */
    private String buildGenerationRequirement(
            ChangeAnalysis analysis, String requirement, List<String> changedPaths) {
        StringBuilder builder = new StringBuilder(requirement);
        builder.append(CHANGE_CASE_TRIGGER_SCENARIO_HEADER)
                .append(resolveTriggerScenario(analysis.getTriggerSource()));
        if (StringUtils.isNotNull(analysis.getManualDescription())) {
            String manualDescription = analysis.getManualDescription().trim();
            if (!manualDescription.isEmpty()) {
                builder.append(CHANGE_CASE_MANUAL_DESCRIPTION_HEADER).append(manualDescription);
            }
        }
        if (!changedPaths.isEmpty()) {
            builder.append(CHANGED_PATH_HEADER).append(String.join(CHANGED_PATH_SEPARATOR, changedPaths));
        }
        builder.append(CHANGE_CASE_COVERAGE_GUIDANCE);
        return builder.toString();
    }

    /**
     * 解析触发场景文案
     *
     * @param triggerSource 触发来源编码
     * @return 触发场景描述
     */
    private String resolveTriggerScenario(String triggerSource) {
        SourceType sourceType = SourceType.fromCode(triggerSource);
        return Objects.nonNull(sourceType) ? sourceType.getDescription() : CHANGE_CASE_TRIGGER_SCENARIO_DEFAULT;
    }
}
