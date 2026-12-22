package com.dwl.service.test_management.application.service;

import com.dwl.common.enums.execution.ActionType;
import com.dwl.common.enums.execution.AssertType;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.service.test_management.application.port.dto.AiGeneratedStep;

import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;
import static com.dwl.common.util.text.TextUtils.firstNonBlankOrEmpty;

/**
 * 用例草稿步骤装配器
 * <p>
 * 把带 action/target/value 的草稿步骤与断言文本映射为用例步骤，AI 生成与外部导入共用同一套
 * 映射规则，避免两处维护
 *
 * @Author ByDWL
 */
public final class CaseStepDraftAssembler {

    /**
     * 私有构造函数，防止实例化
     */
    private CaseStepDraftAssembler() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 追加草稿步骤与断言
     * <p>
     * 显式映射：navigate -> navigate，verify 等已知动作 -> 对应动作，
     * 未知动作与断言 -> assert + text_match；无任何步骤时补一条以用例名断言的步骤
     *
     * @param testCase   用例聚合根
     * @param steps      草稿步骤
     * @param assertions 断言文本列表
     */
    public static void append(TestCase testCase, List<AiGeneratedStep> steps, List<String> assertions) {
        append(testCase, steps, assertions, false);
    }

    /**
     * 追加草稿步骤与断言，并可按登录配置前置登录步骤
     * <p>
     * includeLogin=true 时在步骤 1 插入登录动作，登录接口、请求参数与令牌提取由执行节点按字典配置完成
     *
     * @param testCase     用例聚合根
     * @param steps        草稿步骤
     * @param assertions   断言文本列表
     * @param includeLogin 是否前置登录步骤
     */
    public static void append(TestCase testCase, List<AiGeneratedStep> steps, List<String> assertions,
                              boolean includeLogin) {
        int order = 1;
        boolean hasContent = false;
        List<AiGeneratedStep> effectiveSteps = Objects.isNull(steps) ? List.of() : steps;
        boolean hasLoginStep = effectiveSteps.stream()
                .anyMatch(step -> Objects.nonNull(step)
                        && ActionType.LOGIN.getCode().equalsIgnoreCase(step.getAction()));
        if (includeLogin && !hasLoginStep) {
            testCase.addStep(order++, null, ActionType.LOGIN.getCode(), null, null, null, null);
        }
        for (AiGeneratedStep step : effectiveSteps) {
            order = appendStep(testCase, step, order);
            hasContent = true;
        }
        if (Objects.nonNull(assertions)) {
            for (String assertion : assertions) {
                if (Objects.isNull(assertion) || assertion.isBlank()) {
                    continue;
                }
                testCase.addStep(order++, null, ActionType.ASSERT.getCode(), null,
                        AssertType.TEXT_MATCH.getCode(), assertion, null);
                hasContent = true;
            }
        }
        if (!hasContent) {
            testCase.addStep(order, null, ActionType.ASSERT.getCode(), null,
                    AssertType.TEXT_MATCH.getCode(), testCase.getCaseName(), null);
        }
    }

    /**
     * 追加单步并按规则映射
     *
     * @param testCase 用例聚合根
     * @param step     草稿步骤
     * @param order    当前顺序
     * @return 下一个顺序
     */
    private static int appendStep(TestCase testCase, AiGeneratedStep step, int order) {
        String action = Objects.isNull(step.getAction()) ? "" : step.getAction().trim();
        if (ActionType.NAVIGATE.getCode().equalsIgnoreCase(action)) {
            testCase.addStep(order++, null, ActionType.NAVIGATE.getCode(),
                    firstNonBlankOrEmpty(step.getTarget(), step.getValue()), null, null, null);
            return order;
        }
        ActionType mapped = ActionType.fromCode(action);
        if (Objects.nonNull(mapped) && mapped != ActionType.NAVIGATE) {
            testCase.addStep(order++, null, mapped.getCode(),
                    firstNonBlankOrEmpty(step.getValue(), step.getTarget()), null, null, null);
            return order;
        }
        testCase.addStep(order++, null, ActionType.ASSERT.getCode(), null,
                AssertType.TEXT_MATCH.getCode(), firstNonBlankOrEmpty(step.getValue(), step.getTarget()), null);
        return order;
    }
}
