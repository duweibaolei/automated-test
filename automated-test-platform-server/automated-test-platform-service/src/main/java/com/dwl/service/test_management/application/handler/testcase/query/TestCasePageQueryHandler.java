package com.dwl.service.test_management.application.handler.testcase.query;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.page.PageQueryExecutor;
import com.dwl.common.result.PageResult;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.test_management.mapper.testcase.TestCaseMapper;
import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import com.dwl.model.domain.test_management.aggregate.CaseTag;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.aggregate.TestDataSet;
import com.dwl.service.test_management.application.assembler.TestCaseVoAssembler;
import com.dwl.service.test_management.application.handler.testcase.detail.CaseDataSetLoader;
import com.dwl.service.test_management.application.handler.testcase.detail.CaseTagLinkLoader;
import com.dwl.service.test_management.application.query.TestCasePageQuery;
import com.dwl.service.test_management.application.vo.testcase.TestCaseVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 测试用例分页查询处理器
 * <p>
 * CQRS 读操作，直接使用本域 Mapper 组装 VO，不经过领域模型；
 * 标签、链路与数据集按当页用例 ID 批量读取，避免逐行查询
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TestCasePageQueryHandler {

    /** 协作依赖：{@link TestCaseMapper} */
    private final TestCaseMapper testCaseMapper;
    /** 协作依赖：{@link CaseTagLinkLoader} */
    private final CaseTagLinkLoader caseTagLinkLoader;
    /** 协作依赖：{@link CaseDataSetLoader} */
    private final CaseDataSetLoader caseDataSetLoader;

    /**
     * 处理测试用例分页查询
     *
     * @param query 测试用例分页查询
     * @return 分页结果
     */
    public PageResult<TestCaseVO> handle(TestCasePageQuery query) {
        String keyword = query.getKeyword();
        LambdaQueryWrapper<TestCase> wrapper = new LambdaQueryWrapper<TestCase>()
                .and(StringUtils.isNotNull(keyword), item -> item
                        .like(TestCase::getCaseNo, keyword)
                        .or()
                        .like(TestCase::getCaseName, keyword))
                .like(StringUtils.isNotNull(query.getModuleName()), TestCase::getModuleName, query.getModuleName())
                .eq(StringUtils.isNotNull(query.getStatus()), TestCase::getStatus, query.getStatus())
                .eq(StringUtils.isNotNull(query.getPriority()), TestCase::getPriority, query.getPriority())
                .eq(StringUtils.isNotNull(query.getSource()), TestCase::getSource, query.getSource())
                .eq(StringUtils.isNotNull(query.getAutomationStatus()), TestCase::getAutomationStatus,
                        query.getAutomationStatus())
                .orderByDesc(TestCase::getCreatedAt);
        return PageQueryExecutor.executeBatch(query,
                page -> testCaseMapper.selectPage(page, wrapper), this::assembleVos);
    }

    /**
     * 组装当页用例并补充标签、链路和数据集
     *
     * @param records 当页用例
     * @return 用例视图列表
     */
    private List<TestCaseVO> assembleVos(List<TestCase> records) {
        List<TestCaseVO> voList = records.stream()
                .map(TestCaseVoAssembler::toVO)
                .collect(Collectors.toList());
        enrichBindings(records, voList);
        return voList;
    }

    /**
     * 批量填充当页用例的标签、链路与数据集
     *
     * @param records 当页用例
     * @param voList  当页视图对象
     */
    private void enrichBindings(List<TestCase> records, List<TestCaseVO> voList) {
        if (records.isEmpty() || voList.isEmpty()) {
            return;
        }
        List<Long> caseIds = records.stream().map(TestCase::getId).toList();
        Map<Long, TestCaseVO> voById = voList.stream()
                .collect(Collectors.toMap(TestCaseVO::getId, Function.identity()));
        applyTags(caseTagLinkLoader.loadTagsByCase(caseIds), voById);
        applyLinks(caseTagLinkLoader.loadLinksByCase(caseIds), voById);
        applyDataSets(caseDataSetLoader.loadDataSetsByCase(caseIds), voById);
        fillEmptyBindings(voList);
    }

    /**
     * 回填当页用例标签视图
     *
     * @param tagsByCase 用例 ID 到标签列表的映射
     * @param voById     用例 ID 到视图对象的映射
     */
    private void applyTags(Map<Long, List<CaseTag>> tagsByCase, Map<Long, TestCaseVO> voById) {
        tagsByCase.forEach((caseId, tags) -> {
            TestCaseVO vo = voById.get(caseId);
            if (Objects.nonNull(vo)) {
                vo.setTags(TestCaseVoAssembler.toTagBriefVOs(tags));
            }
        });
    }

    /**
     * 回填当页用例链路视图
     *
     * @param linksByCase 用例 ID 到链路列表的映射
     * @param voById      用例 ID 到视图对象的映射
     */
    private void applyLinks(Map<Long, List<BusinessLink>> linksByCase, Map<Long, TestCaseVO> voById) {
        linksByCase.forEach((caseId, links) -> {
            TestCaseVO vo = voById.get(caseId);
            if (Objects.nonNull(vo)) {
                vo.setLinks(TestCaseVoAssembler.toLinkBriefVOs(links));
            }
        });
    }

    /**
     * 回填当页用例数据集视图
     *
     * @param dataSetsByCase 用例 ID 到数据集列表的映射
     * @param voById         用例 ID 到视图对象的映射
     */
    private void applyDataSets(Map<Long, List<TestDataSet>> dataSetsByCase, Map<Long, TestCaseVO> voById) {
        dataSetsByCase.forEach((caseId, dataSets) -> {
            TestCaseVO vo = voById.get(caseId);
            if (Objects.nonNull(vo)) {
                vo.setDataSets(TestCaseVoAssembler.toDataSetBriefVOs(dataSets));
            }
        });
    }

    /**
     * 未绑定任何标签、链路或数据集的用例返回空列表，便于前端统一渲染
     *
     * @param voList 当页视图对象
     */
    private void fillEmptyBindings(List<TestCaseVO> voList) {
        for (TestCaseVO vo : voList) {
            if (Objects.isNull(vo.getTags())) {
                vo.setTags(List.of());
            }
            if (Objects.isNull(vo.getLinks())) {
                vo.setLinks(List.of());
            }
            if (Objects.isNull(vo.getDataSets())) {
                vo.setDataSets(List.of());
            }
        }
    }
}