package com.dwl.service.test_management.application.service.testcase.generation;

import com.dwl.common.enums.execution.ActionType;
import com.dwl.model.domain.test_management.aggregate.PageElement;
import com.dwl.model.domain.test_management.repository.PageElementRepository;
import com.dwl.service.test_management.application.port.dto.AiGeneratedStep;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * 生成用例页面元素自动沉淀器测试
 * <p>
 * 覆盖选择器识别、自然语言兜底定位、既有元素复用与非元素动作跳过
 *
 * @Author ByDWL
 */
class GeneratedCaseElementBinderTest {

    private final PageElementRepository pageElementRepository = mock(PageElementRepository.class);

    private final GeneratedCaseElementBinder binder = new GeneratedCaseElementBinder(pageElementRepository);

    @BeforeEach
    void setUp() {
        when(pageElementRepository.save(any())).thenAnswer(invocation -> {
            PageElement element = invocation.getArgument(0);
            element.setId(777L);
            return element;
        });
    }

    @Test
    @DisplayName("识别 CSS、XPath 与显式前缀定位并沉淀页面元素")
    void shouldParseExplicitAndSelectorTargets() {
        when(pageElementRepository.findByLocator(any(), anyString(), anyString())).thenReturn(null);
        List<AiGeneratedStep> steps = List.of(
                step("click", "#login-btn"),
                step("click", "//button[@id='submit']"),
                step("click", "data-testid=login-submit"),
                step("navigate", "/home"),
                step("verify", "登录成功"));

        Map<Integer, Long> result = binder.bindElements("订单模块", steps);

        assertThat(result).containsOnlyKeys(0, 1, 2);
        assertThat(result.values()).containsOnly(777L);
        ArgumentCaptor<PageElement> captor = ArgumentCaptor.forClass(PageElement.class);
        verify(pageElementRepository, times(3)).save(captor.capture());
        assertThat(captor.getAllValues()).extracting(PageElement::getLocatorType)
                .containsExactly("css", "xpath", "data-testid");
        assertThat(captor.getAllValues()).extracting(PageElement::getLocatorValue)
                .containsExactly("#login-btn", "//button[@id='submit']", "login-submit");
        assertThat(captor.getAllValues()).extracting(PageElement::getPageName)
                .containsOnly("订单模块");
        assertThat(captor.getAllValues()).extracting(PageElement::getSource)
                .containsOnly("auto");
        assertThat(captor.getAllValues()).allSatisfy(element -> {
            assertThat(element.getElementCode()).startsWith("auto_");
            assertThat(element.getDescription()).contains("原始目标");
        });
    }

    @Test
    @DisplayName("自然语言目标按 data-testid 兜底生成稳定定位")
    void shouldUseFallbackTestIdForNaturalLanguageTarget() {
        when(pageElementRepository.findByLocator(any(), anyString(), anyString())).thenReturn(null);

        Map<Integer, Long> first = binder.bindElements("报工管理", List.of(step("click", "登录按钮")));
        Map<Integer, Long> second = binder.bindElements("报工管理", List.of(step("click", "登录按钮")));

        assertThat(first).containsKey(0);
        assertThat(second).containsKey(0);
        ArgumentCaptor<PageElement> captor = ArgumentCaptor.forClass(PageElement.class);
        verify(pageElementRepository, times(2)).save(captor.capture());
        List<PageElement> saved = captor.getAllValues();
        assertThat(saved.get(0).getLocatorType()).isEqualTo("data-testid");
        assertThat(saved.get(0).getLocatorValue()).startsWith("auto-");
        assertThat(saved.get(0).getLocatorValue()).isEqualTo(saved.get(1).getLocatorValue());
        assertThat(saved.get(0).getElementCode()).isEqualTo(saved.get(1).getElementCode());
    }

    @Test
    @DisplayName("同页面同定位符已存在时复用既有元素")
    void shouldReuseExistingElement() {
        PageElement existing = mock(PageElement.class);
        when(existing.getId()).thenReturn(321L);
        when(pageElementRepository.findByLocator("订单模块", "css", "#login-btn")).thenReturn(existing);

        Map<Integer, Long> result = binder.bindElements("订单模块",
                List.of(step("click", "#login-btn")));

        assertThat(result).containsEntry(0, 321L);
        verify(pageElementRepository, never()).save(any());
    }

    @Test
    @DisplayName("空步骤与空目标安全跳过")
    void shouldSkipEmptyStepsAndBlankTargets() {
        assertThat(binder.bindElements("订单模块", null)).isEmpty();
        assertThat(binder.bindElements("订单模块", List.of())).isEmpty();
        Map<Integer, Long> result = binder.bindElements("订单模块", List.of(
                step("click", "  "), step(ActionType.NAVIGATE.getCode(), "/home")));

        assertThat(result).isEmpty();
        verifyNoInteractions(pageElementRepository);
    }

    private AiGeneratedStep step(String action, String target) {
        return AiGeneratedStep.builder().action(action).target(target).build();
    }
}
