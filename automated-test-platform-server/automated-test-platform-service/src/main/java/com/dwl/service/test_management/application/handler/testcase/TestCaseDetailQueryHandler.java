package com.dwl.service.test_management.application.handler.testcase;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.test_management.mapper.dataset.CaseDataSetRelationMapper;
import com.dwl.dao.test_management.mapper.dataset.TestDataSetMapper;
import com.dwl.dao.test_management.mapper.link.BusinessLinkMapper;
import com.dwl.dao.test_management.mapper.link.CaseLinkRelationMapper;
import com.dwl.dao.test_management.mapper.tag.CaseTagMapper;
import com.dwl.dao.test_management.mapper.tag.CaseTagRelationMapper;
import com.dwl.dao.test_management.mapper.testcase.TestCaseMapper;
import com.dwl.dao.test_management.mapper.testcase.scope.CaseScopeRelationMapper;
import com.dwl.dao.test_management.mapper.testcase.step.CaseStepMapper;
import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import com.dwl.model.domain.test_management.aggregate.CaseTag;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.aggregate.TestDataSet;
import com.dwl.model.domain.test_management.entity.*;
import com.dwl.service.test_management.application.assembler.TestCaseVoAssembler;
import com.dwl.service.test_management.application.query.TestCaseDetailQuery;
import com.dwl.service.test_management.application.vo.testcase.TestCaseDetailVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 测试用例详情查询处理器
 * <p>
 * CQRS 读操作，主表、覆盖范围、标签与链路分别读取后组装，不做跨聚合校验
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        测试用例详情查询处理器
        
        CQRS 读操作，主表、覆盖范围、标签与链路分别读取后组装，不做跨聚合校验
        """)
public class TestCaseDetailQueryHandler {

    private final TestCaseMapper testCaseMapper;
    private final CaseScopeRelationMapper caseScopeRelationMapper;
    private final CaseStepMapper caseStepMapper;
    private final CaseTagRelationMapper caseTagRelationMapper;
    private final CaseLinkRelationMapper caseLinkRelationMapper;
    private final CaseTagMapper caseTagMapper;
    private final BusinessLinkMapper businessLinkMapper;
    private final CaseDataSetRelationMapper caseDataSetRelationMapper;
    private final TestDataSetMapper testDataSetMapper;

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

        // 标签与链路按关联顺序读取，便于前端稳定展示
        List<Long> tagIds = caseTagRelationMapper.selectList(new LambdaQueryWrapper<CaseTagRelation>()
                        .eq(CaseTagRelation::getCaseId, testCase.getId())
                        .orderByAsc(CaseTagRelation::getId))
                .stream()
                .map(CaseTagRelation::getTagId)
                .toList();
        List<Long> linkIds = caseLinkRelationMapper.selectList(new LambdaQueryWrapper<CaseLinkRelation>()
                        .eq(CaseLinkRelation::getCaseId, testCase.getId())
                        .orderByAsc(CaseLinkRelation::getId))
                .stream()
                .map(CaseLinkRelation::getLinkId)
                .toList();
        List<Long> dataSetIds = caseDataSetRelationMapper.selectList(new LambdaQueryWrapper<CaseDataSetRelation>()
                        .eq(CaseDataSetRelation::getCaseId, testCase.getId())
                        .orderByAsc(CaseDataSetRelation::getId))
                .stream()
                .map(CaseDataSetRelation::getDataSetId)
                .toList();

        // 步骤按顺序读取，供详情展示与 AI 建议合并对比
        List<CaseStep> steps = caseStepMapper.selectList(new LambdaQueryWrapper<CaseStep>()
                .eq(CaseStep::getCaseId, testCase.getId())
                .orderByAsc(CaseStep::getStepOrder)
                .orderByAsc(CaseStep::getId));

        return TestCaseVoAssembler.toDetailVO(testCase, relations,
                orderedTags(tagIds), orderedLinks(linkIds), orderedDataSets(dataSetIds), steps);
    }

    /**
     * 按关联顺序返回标签
     *
     * @param tagIds 标签 ID 列表
     * @return 标签列表
     */
    private List<CaseTag> orderedTags(List<Long> tagIds) {
        if (tagIds.isEmpty()) {
            return List.of();
        }
        Map<Long, CaseTag> tagMap = caseTagMapper.selectByIds(tagIds).stream()
                .collect(Collectors.toMap(CaseTag::getId, Function.identity()));
        return tagIds.stream().map(tagMap::get).filter(Objects::nonNull).toList();
    }

    /**
     * 按关联顺序返回链路
     *
     * @param linkIds 链路 ID 列表
     * @return 链路列表
     */
    private List<BusinessLink> orderedLinks(List<Long> linkIds) {
        if (linkIds.isEmpty()) {
            return List.of();
        }
        Map<Long, BusinessLink> linkMap = businessLinkMapper.selectByIds(linkIds).stream()
                .collect(Collectors.toMap(BusinessLink::getId, Function.identity()));
        return linkIds.stream().map(linkMap::get).filter(Objects::nonNull).toList();
    }

    /**
     * 按关联顺序返回测试数据集
     *
     * @param dataSetIds 数据集 ID 列表
     * @return 数据集列表
     */
    private List<TestDataSet> orderedDataSets(List<Long> dataSetIds) {
        if (dataSetIds.isEmpty()) {
            return List.of();
        }
        Map<Long, TestDataSet> dataSetMap = testDataSetMapper.selectByIds(dataSetIds).stream()
                .collect(Collectors.toMap(TestDataSet::getId, Function.identity()));
        return dataSetIds.stream().map(dataSetMap::get).filter(Objects::nonNull).toList();
    }
}
