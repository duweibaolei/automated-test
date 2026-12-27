package com.dwl.dao.test_management.infrastructure.acl.support;

import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.code_analysis.impact.ImpactKind;
import com.dwl.common.enums.testmanagement.ScopeType;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.entity.AffectedScope;
import com.dwl.model.domain.code_analysis.policy.CaseSelectionPolicy;
import com.dwl.model.domain.test_management.entity.CaseScopeRelation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static com.dwl.common.constant.common.ScopeConstant.PATH_WILDCARD;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.CHANGE_CASE_COVERAGE_GUIDANCE;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.CHANGE_CASE_DEFAULT_MODULE_NAME;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.CHANGE_CASE_MANUAL_DESCRIPTION_HEADER;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.CHANGE_CASE_MODULE_NAME_MAX_LENGTH;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.CHANGE_CASE_TRIGGER_SCENARIO_DEFAULT;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.CHANGE_CASE_TRIGGER_SCENARIO_HEADER;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.CHANGED_PATH_HEADER;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.CHANGED_PATH_SEPARATOR;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.MAX_CHANGED_PATHS;

/**
 * 自动生成用例目标解析支撑
 * <p>
 * 承载路由页面范围判定、模块名解析、变更路径收集与生成需求增强等纯规则，
 * 供 {@code ChangeCaseTargetAcl} 编排调用
 *
 * @Author ByDWL
 */
public final class ChangeCaseTargetSupport {

    private ChangeCaseTargetSupport() {
    }

    /**
     * 判断影响范围是否为可用于生成用例的前端页面路由
     * 只接受已入选回归、非符号级、已回填为路由路径（以 / 开头且不含通配符）的前端页面范围。
     *
     * @param scope 影响范围
     * @return true 表示可作为页面目标
     */
    public static boolean isRoutePageScope(AffectedScope scope) {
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
    public static String resolveRouteModuleName(AffectedScope scope, String routePath) {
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
    public static Map<Long, List<String>> groupFrontendPages(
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
    public static List<String> collectChangedPaths(List<CaseSelectionPolicy.ScopeView> scopeViews) {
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
    public static String buildGenerationRequirement(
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
    private static String resolveTriggerScenario(String triggerSource) {
        SourceType sourceType = SourceType.fromCode(triggerSource);
        return Objects.nonNull(sourceType) ? sourceType.getDescription() : CHANGE_CASE_TRIGGER_SCENARIO_DEFAULT;
    }
}