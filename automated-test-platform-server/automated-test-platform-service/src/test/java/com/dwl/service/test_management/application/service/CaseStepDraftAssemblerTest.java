package com.dwl.service.test_management.application.service;

import com.dwl.common.enums.execution.ActionType;
import com.dwl.common.enums.execution.AssertType;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.entity.CaseStep;
import com.dwl.service.test_management.application.port.dto.AiGeneratedStep;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 用例草稿步骤装配测试
 *
 * @Author ByDWL
 */
class CaseStepDraftAssemblerTest {

    @Test
    void shouldKeepNavigationTargetAndActionValueFallbackSeparate() {
        TestCase testCase = testCase();
        List<AiGeneratedStep> steps = List.of(
                AiGeneratedStep.builder().action("navigate").target("  ").value("https://example.com").build(),
                AiGeneratedStep.builder().action("click").target("登录按钮").value("  ").build(),
                AiGeneratedStep.builder().action("verify").target("页面标题").value("登录成功").build());

        CaseStepDraftAssembler.append(testCase, steps, List.of());

        assertThat(testCase.getSteps()).hasSize(3);
        assertThat(testCase.getSteps().get(0).getActionType()).isEqualTo(ActionType.NAVIGATE.getCode());
        assertThat(testCase.getSteps().get(0).getActionValue()).isEqualTo("https://example.com");
        assertThat(testCase.getSteps().get(1).getActionValue()).isEqualTo("登录按钮");
        assertThat(testCase.getSteps().get(2).getActionType()).isEqualTo(ActionType.ASSERT.getCode());
        assertThat(testCase.getSteps().get(2).getAssertType()).isEqualTo(AssertType.TEXT_MATCH.getCode());
        assertThat(testCase.getSteps().get(2).getAssertValue()).isEqualTo("登录成功");
    }

    @Test
    void shouldPrependLoginStepWhenLoginEnabledAndDraftHasNoLoginAction() {
        TestCase testCase = testCase();

        CaseStepDraftAssembler.append(testCase,
                List.of(AiGeneratedStep.builder().action("navigate").target("/home").build()),
                List.of(), true);

        assertThat(testCase.getSteps()).extracting(CaseStep::getActionType)
                .containsExactly(ActionType.LOGIN.getCode(), ActionType.NAVIGATE.getCode());
        assertThat(testCase.getSteps()).extracting(CaseStep::getStepOrder)
                .containsExactly(1, 2);
    }

    @Test
    void shouldNotDuplicateLoginStepWhenDraftAlreadyContainsLoginAction() {
        TestCase testCase = testCase();
        List<AiGeneratedStep> steps = List.of(
                AiGeneratedStep.builder().action("login").build(),
                AiGeneratedStep.builder().action("navigate").target("/home").build());

        CaseStepDraftAssembler.append(testCase, steps, List.of(), true);

        assertThat(testCase.getSteps()).extracting(CaseStep::getActionType)
                .containsExactly(ActionType.LOGIN.getCode(), ActionType.NAVIGATE.getCode());
        assertThat(testCase.getSteps()).extracting(CaseStep::getStepOrder)
                .containsExactly(1, 2);
    }

    @Test
    void shouldKeepUnresolvedValuesAsEmptyStringAndFallbackToCaseName() {
        TestCase testCase = testCase();

        CaseStepDraftAssembler.append(testCase,
                List.of(AiGeneratedStep.builder().action("unknown").target(" ").value(null).build()), null);

        CaseStep step = testCase.getSteps().get(0);
        assertThat(step.getAssertValue()).isEmpty();

        TestCase emptyCase = testCase();
        CaseStepDraftAssembler.append(emptyCase, List.of(), List.of(" "));
        assertThat(emptyCase.getSteps()).singleElement()
                .extracting(CaseStep::getAssertValue).isEqualTo("登录用例");
    }

    @Test
    void shouldBindElementIdOnlyToMatchedElementAction() {
        TestCase testCase = testCase();
        List<AiGeneratedStep> steps = List.of(
                AiGeneratedStep.builder().action("click").target("#login").build(),
                AiGeneratedStep.builder().action("navigate").target("/home").build(),
                AiGeneratedStep.builder().action("verify").target("标题").value("成功").build());

        CaseStepDraftAssembler.append(testCase, steps, List.of(), false, Map.of(0, 501L, 1, 502L));

        assertThat(testCase.getSteps().get(0).getElementId()).isEqualTo(501L);
        assertThat(testCase.getSteps().get(1).getElementId()).isNull();
        assertThat(testCase.getSteps().get(2).getElementId()).isNull();
    }

    private TestCase testCase() {
        return TestCase.builder().caseName("登录用例").build();
    }
}
