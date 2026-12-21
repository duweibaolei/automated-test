package com.dwl.model.domain.code_analysis.policy;

import com.dwl.common.enums.code_analysis.FileChangeType;
import com.dwl.common.enums.code_analysis.impact.ImpactKind;
import com.dwl.common.enums.testmanagement.AffectedType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.*;

import static com.dwl.common.constant.common.ScopeConstant.PATH_WILDCARD;
import static com.dwl.common.util.StringUtils.isNotNull;
import static com.dwl.common.util.path.PathUtils.normalizeSeparators;

/**
 * 用例圈选策略
 * <p>
 * 变更分析完成后的受影响用例圈选规则集中在此处，便于后续单点替换：
 * 只圈选已入选回归且非符号类的影响范围，按用例声明的路径模式匹配，
 * 并把文件变更类型映射为用例受影响类型。
 *
 * @Author ByDWL
 */
@Schema(description = """
        用例圈选策略
        
        变更分析完成后的受影响用例圈选规则集中在此处，便于后续单点替换：
        只圈选已入选回归且非符号类的影响范围，按用例声明的路径模式匹配，
        并把文件变更类型映射为用例受影响类型。
        """)
public final class CaseSelectionPolicy {

    private CaseSelectionPolicy() {
    }

    /**
     * 判断影响范围是否参与圈选
     * <p>
     * 条件：已入选回归、影响类型非 symbol/changed_symbol、范围类型与路径非空。
     *
     * @param scope 影响范围视图
     * @return true 表示参与圈选
     */
    public static boolean selectable(ScopeView scope) {
        if (Objects.isNull(scope)) {
            return false;
        }
        if (!Integer.valueOf(1).equals(scope.selectedForRegression())) {
            return false;
        }
        if (ImpactKind.SYMBOL.getCode().equals(scope.impactKind())
                || ImpactKind.CHANGED_SYMBOL.getCode().equals(scope.impactKind())) {
            return false;
        }
        return isNotNull(scope.scopeType()) && isNotNull(scope.scopePath());
    }

    /**
     * 判断源码路径是否命中路径模式
     * <p>
     * 模式以 * 结尾时做前缀匹配，其余情况做精确匹配；路径分隔符统一按 / 处理。
     * 仅支持尾部通配，中间出现的 * 按字面量处理。
     *
     * @param pattern   路径模式
     * @param scopePath 源码路径
     * @return true 表示命中
     */
    public static boolean matches(String pattern, String scopePath) {
        if (!isNotNull(pattern) || !isNotNull(scopePath)) {
            return false;
        }
        String normalizedPattern = normalizeSeparators(pattern.trim());
        String normalizedPath = normalizeSeparators(scopePath.trim());
        if (normalizedPattern.endsWith(PATH_WILDCARD)) {
            String prefix = normalizedPattern.substring(0, normalizedPattern.length() - 1);
            return !prefix.isEmpty() && normalizedPath.startsWith(prefix);
        }
        return normalizedPattern.equals(normalizedPath);
    }

    /**
     * 推导用例受影响类型
     * <p>
     * 直接/传递依赖方一律为风险影响；变更文件按文件变更类型映射：
     * 新增→新增影响，删除→删除影响，修改/重命名→修改影响，未知→风险影响。
     *
     * @param impactKind 影响类型
     * @param changeType 文件变更类型
     * @return 用例受影响类型编码
     */
    public static String resolveAffectedType(String impactKind, String changeType) {
        if (ImpactKind.DIRECT_DEPENDENT.getCode().equals(impactKind)
                || ImpactKind.TRANSITIVE_DEPENDENT.getCode().equals(impactKind)) {
            return AffectedType.RISK_AFFECTED.getCode();
        }
        String normalized = FileChangeType.normalize(changeType);
        if (FileChangeType.ADDED.getCode().equals(normalized)) {
            return AffectedType.ADDED.getCode();
        }
        if (FileChangeType.DELETED.getCode().equals(normalized)) {
            return AffectedType.DELETED.getCode();
        }
        if (FileChangeType.MODIFIED.getCode().equals(normalized)
                || FileChangeType.RENAMED.getCode().equals(normalized)) {
            return AffectedType.MODIFIED.getCode();
        }
        return AffectedType.RISK_AFFECTED.getCode();
    }

    /**
     * 生成圈选计划
     * <p>
     * 同一用例命中多条范围时按 added > deleted > modified > risk_affected 合并；
     * 已存在关联的用例直接排除，保证重复投递不会重复写入。
     *
     * @param analysisId      分析 ID
     * @param scopes          影响范围视图列表
     * @param rules           用例路径规则列表
     * @param existingCaseIds 已有关联的用例 ID 集合（可为空）
     * @return 待写入的用例关联计划，按用例 ID 升序
     */
    public static List<SelectionItem> plan(Long analysisId, List<ScopeView> scopes,
                                           List<RuleView> rules, Set<Long> existingCaseIds) {
        if (Objects.isNull(analysisId) || Objects.isNull(scopes) || Objects.isNull(rules)
                || scopes.isEmpty() || rules.isEmpty()) {
            return List.of();
        }

        Set<Long> existing = Objects.isNull(existingCaseIds) ? Set.of() : new HashSet<>(existingCaseIds);
        Map<Long, String> typeByCase = new HashMap<>();
        for (RuleView rule : rules) {
            if (Objects.isNull(rule) || Objects.isNull(rule.caseId())
                    || !isNotNull(rule.scopeType()) || !isNotNull(rule.scopePathPattern())) {
                continue;
            }
            for (ScopeView scope : scopes) {
                if (!selectable(scope) || !rule.scopeType().equalsIgnoreCase(scope.scopeType())) {
                    continue;
                }
                if (!matches(rule.scopePathPattern(), scope.scopePath())) {
                    continue;
                }
                String affectedType = resolveAffectedType(scope.impactKind(), scope.changeType());
                typeByCase.merge(rule.caseId(), affectedType, CaseSelectionPolicy::higherPriority);
            }
        }

        List<SelectionItem> items = new ArrayList<>();
        typeByCase.entrySet().stream()
                .filter(entry -> !existing.contains(entry.getKey()))
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> items.add(
                        new SelectionItem(entry.getKey(), analysisId, entry.getValue())));
        return items;
    }

    /**
     * 合并同一用例的受影响类型，取优先级更高者
     *
     * @param left  已有类型
     * @param right 新类型
     * @return 优先级更高的类型
     */
    private static String higherPriority(String left, String right) {
        return priority(left) >= priority(right) ? left : right;
    }

    /**
     * 受影响类型优先级
     *
     * @param affectedType 受影响类型
     * @return 优先级数值
     */
    private static int priority(String affectedType) {
        if (AffectedType.ADDED.getCode().equals(affectedType)) {
            return 4;
        }
        if (AffectedType.DELETED.getCode().equals(affectedType)) {
            return 3;
        }
        if (AffectedType.MODIFIED.getCode().equals(affectedType)) {
            return 2;
        }
        return 1;
    }

    /**
     * 影响范围视图
     * <p>
     * 圈选策略的只读输入，由 ACL 从 affected_scope 映射，避免策略依赖其他域实体
     *
     * @param scopeType             范围类型
     * @param scopePath             源码路径
     * @param impactKind            影响类型
     * @param changeType            文件变更类型
     * @param selectedForRegression 入选标记
     */
    @Schema(description = "影响范围视图，圈选策略的只读输入，由 ACL 从 affected_scope 映射，避免策略依赖其他域实体。")
    public record ScopeView(String scopeType, String scopePath, String impactKind,
                            String changeType, Integer selectedForRegression) {
    }

    /**
     * 用例路径规则视图
     *
     * @param caseId           用例 ID
     * @param scopeType        范围类型
     * @param scopePathPattern 用例路径模式
     */
    @Schema(description = "用例路径规则视图。")
    public record RuleView(Long caseId, String scopeType, String scopePathPattern) {
    }

    /**
     * 圈选结果项
     *
     * @param caseId       用例 ID
     * @param analysisId   分析 ID
     * @param affectedType 受影响类型
     */
    @Schema(description = "圈选结果项。")
    public record SelectionItem(Long caseId, Long analysisId, String affectedType) {
    }
}