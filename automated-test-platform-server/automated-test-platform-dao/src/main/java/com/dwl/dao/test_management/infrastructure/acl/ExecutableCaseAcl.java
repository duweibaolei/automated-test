package com.dwl.dao.test_management.infrastructure.acl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.test_management.mapper.element.PageElementMapper;
import com.dwl.dao.test_management.mapper.testcase.TestCaseMapper;
import com.dwl.dao.test_management.mapper.testcase.step.CaseStepMapper;
import com.dwl.model.domain.execution.port.context.ExecutableCase;
import com.dwl.model.domain.execution.port.context.ExecutableStep;
import com.dwl.model.domain.execution.port.testcase.ExecutableCasePort;
import com.dwl.model.domain.test_management.aggregate.PageElement;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.entity.CaseStep;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 可执行用例 ACL
 * <p>
 * 实现执行管控域定义的 ExecutableCasePort，在测试管理域内读取用例、步骤与页面元素，组装为执行域的最小执行定义，不对外暴露测试管理域的聚合根。
 *
 * @Author ByDWL
 */
@Schema(description = """
        可执行用例 ACL
        
        实现执行管控域定义的 ExecutableCasePort，在测试管理域内读取用例、步骤与页面元素，组装为执行域的最小执行定义，不对外暴露测试管理域的聚合根。
        """)
@Slf4j
@Repository
@RequiredArgsConstructor
public class ExecutableCaseAcl implements ExecutableCasePort {

    private final TestCaseMapper testCaseMapper;
    private final CaseStepMapper caseStepMapper;
    private final PageElementMapper pageElementMapper;

    /**
     * 按 ID 批量查询可执行用例
     *
     * @param caseIds 用例 ID 集合
     * @return 已存在的可执行用例
     */
    @Override
    public List<ExecutableCase> findByIds(Collection<Long> caseIds) {
        if (Objects.isNull(caseIds) || caseIds.isEmpty()) {
            return List.of();
        }
        List<TestCase> cases = testCaseMapper.selectList(new LambdaQueryWrapper<TestCase>()
                .in(TestCase::getId, caseIds));
        if (cases.isEmpty()) {
            return List.of();
        }

        List<Long> existingCaseIds = cases.stream().map(TestCase::getId).toList();
        List<CaseStep> steps = caseStepMapper.selectList(new LambdaQueryWrapper<CaseStep>()
                .in(CaseStep::getCaseId, existingCaseIds)
                .orderByAsc(CaseStep::getStepOrder));
        Map<Long, PageElement> elementMap = loadElements(steps);
        Map<Long, List<CaseStep>> stepsByCase = steps.stream()
                .collect(Collectors.groupingBy(CaseStep::getCaseId));

        return cases.stream()
                .map(testCase -> new ExecutableCase(
                        testCase.getId(), testCase.getCaseNo(), testCase.getCaseName(),
                        stepsByCase.getOrDefault(testCase.getId(), List.of()).stream()
                                .map(step -> toExecutableStep(step, resolveElement(elementMap, step)))
                                .toList()))
                .toList();
    }

    /**
     * 加载步骤引用的页面元素
     *
     * @param steps 用例步骤
     * @return 元素 ID 到元素的映射
     */
    private Map<Long, PageElement> loadElements(List<CaseStep> steps) {
        Set<Long> elementIds = steps.stream()
                .map(CaseStep::getElementId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (elementIds.isEmpty()) {
            return Map.of();
        }
        return pageElementMapper.selectList(new LambdaQueryWrapper<PageElement>()
                        .in(PageElement::getId, elementIds))
                .stream()
                .collect(Collectors.toMap(PageElement::getId, Function.identity(),
                        (existing, ignored) -> existing));
    }

    /**
     * 解析步骤引用的页面元素
     * <p>
     * 无元素步骤（navigate 等）的 elementId 为 null，不可直接用于查询不可变 Map，否则抛 NPE。
     *
     * @param elementMap 元素 ID 到元素的映射
     * @param step       用例步骤
     * @return 页面元素，无引用时为 null
     */
    private PageElement resolveElement(Map<Long, PageElement> elementMap, CaseStep step) {
        Long elementId = step.getElementId();
        return Objects.isNull(elementId) ? null : elementMap.get(elementId);
    }

    /**
     * 步骤实体转执行步骤读模型
     *
     * @param step    用例步骤
     * @param element 页面元素，可为 null
     * @return 执行步骤读模型
     */
    private ExecutableStep toExecutableStep(CaseStep step, PageElement element) {
        return new ExecutableStep(
                step.getStepOrder(), step.getElementId(), step.getActionType(), step.getActionValue(),
                step.getAssertType(), step.getAssertValue(), step.getWaitTimeout(), step.getDescription(),
                Objects.isNull(element) ? null : element.getLocatorType(),
                Objects.isNull(element) ? null : element.getLocatorValue(),
                Objects.isNull(element) ? null : element.getBackupLocatorType(),
                Objects.isNull(element) ? null : element.getBackupLocatorValue());
    }
}
