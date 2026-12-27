package com.dwl.service.test_management.application.handler.testcase.query;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.test_management.mapper.testcase.TestCaseMapper;
import com.dwl.dao.test_management.mapper.testcase.scope.CaseScopeRelationMapper;
import com.dwl.dao.test_management.mapper.testcase.step.CaseStepMapper;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.entity.CaseScopeRelation;
import com.dwl.model.domain.test_management.entity.CaseStep;
import com.dwl.service.test_management.application.assembler.TestCaseVoAssembler;
import com.dwl.service.test_management.application.handler.testcase.detail.CaseDataSetLoader;
import com.dwl.service.test_management.application.handler.testcase.detail.CaseTagLinkLoader;
import com.dwl.service.test_management.application.query.TestCaseDetailQuery;
import com.dwl.service.test_management.application.vo.testcase.TestCaseDetailVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 测试用例详情查询处理器
 * <p>
 * CQRS 读操作，主表、覆盖范围、步骤与标签/链路/数据集分别读取后组装，不做跨聚合校验
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TestCaseDetailQueryHandler {

    /** 协作依赖：{@link TestCaseMapper} */
    private final TestCaseMapper testCaseMapper;
    /** 协作依赖：{@link CaseScopeRelationMapper} */
    private final CaseScopeRelationMapper caseScopeRelationMapper;
    /** 协作依赖：{@link CaseStepMapper} */
    private final CaseStepMapper caseStepMapper;
    /** 协作依赖：{@link CaseTagLinkLoader} */
    private final CaseTagLinkLoader caseTagLinkLoader;
    /** 协作依赖：{@link CaseDataSetLoader} */
    private final CaseDataSetLoader caseDataSetLoader;

    /**
     * 处理测试用例详情查询
     *
     * @param query 测试用例详情查询
     * @return 用例详情
     */
    public TestCaseDetailVO handle(TestCaseDetailQuery query) {
        TestCase testCase = testCaseMapper.selectById(query.getCaseId());
        if (Objects.isNull(testCase)) {
            throw new BusinessException(ErrorCode.CASE_NOT_FOUND);
        }
        List<CaseScopeRelation> relations = caseScopeRelationMapper.selectList(
                new LambdaQueryWrapper<CaseScopeRelation>()
                        .eq(CaseScopeRelation::getCaseId, testCase.getId())
                        .orderByAsc(CaseScopeRelation::getId));
        // 步骤按顺序读取，供详情展示与 AI 建议合并对比
        List<CaseStep> steps = caseStepMapper.selectList(new LambdaQueryWrapper<CaseStep>()
                .eq(CaseStep::getCaseId, testCase.getId())
                .orderByAsc(CaseStep::getStepOrder)
                .orderByAsc(CaseStep::getId));
        return TestCaseVoAssembler.toDetailVO(testCase, relations,
                caseTagLinkLoader.loadTags(testCase.getId()),
                caseTagLinkLoader.loadLinks(testCase.getId()),
                caseDataSetLoader.loadDataSets(testCase.getId()), steps);
    }
}