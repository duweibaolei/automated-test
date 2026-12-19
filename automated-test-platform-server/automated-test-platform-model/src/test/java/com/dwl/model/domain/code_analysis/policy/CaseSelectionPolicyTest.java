package com.dwl.model.domain.code_analysis.policy;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 用例圈选策略测试
 *
 * @Author ByDWL
 */
class CaseSelectionPolicyTest {

    @Test
    void shouldMatchWindowsSeparatorsAndTrimBlankInput() {
        assertTrue(CaseSelectionPolicy.matches(" src\\main\\java\\* ", "src/main/java/UserController.java"));
        assertTrue(CaseSelectionPolicy.matches("src\\main\\java\\UserController.java",
                " src/main/java/UserController.java "));
        assertFalse(CaseSelectionPolicy.matches(" ", "src/main/java/UserController.java"));
        assertFalse(CaseSelectionPolicy.matches("*", "src/main/java/UserController.java"));
    }

    @Test
    void shouldExcludeBlankScopeAndSymbolImpact() {
        CaseSelectionPolicy.ScopeView blankPath = scope(" ", "src/User.java", "modified", 1);
        CaseSelectionPolicy.ScopeView symbol = scope("backend_service", "src/User.java", "symbol", 1);
        CaseSelectionPolicy.ScopeView unselected = scope("backend_service", "src/User.java", "modified", 0);

        assertFalse(CaseSelectionPolicy.selectable(blankPath));
        assertFalse(CaseSelectionPolicy.selectable(symbol));
        assertFalse(CaseSelectionPolicy.selectable(unselected));
        assertTrue(CaseSelectionPolicy.selectable(
                scope("backend_service", "src/User.java", "modified", 1)));
    }

    @Test
    void shouldUseNormalizedPathWhenPlanningSelections() {
        CaseSelectionPolicy.ScopeView scope = scope("backend_service", "src\\main\\java\\UserController.java",
                "modified", 1);
        CaseSelectionPolicy.RuleView rule = new CaseSelectionPolicy.RuleView(9L, "backend_service",
                "src/main/java/*");

        List<CaseSelectionPolicy.SelectionItem> items = CaseSelectionPolicy.plan(
                3L, List.of(scope), List.of(rule), Set.of());

        assertEquals(1, items.size());
        assertEquals(9L, items.get(0).caseId());
        assertEquals(3L, items.get(0).analysisId());
        assertEquals("modified", items.get(0).affectedType());
    }

    private CaseSelectionPolicy.ScopeView scope(String scopeType, String path, String impactKind, int selected) {
        return new CaseSelectionPolicy.ScopeView(scopeType, path, impactKind, "modified", selected);
    }
}
