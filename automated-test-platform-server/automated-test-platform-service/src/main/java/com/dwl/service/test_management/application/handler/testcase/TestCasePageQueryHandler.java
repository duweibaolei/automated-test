package com.dwl.service.test_management.application.handler.testcase;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.page.PageQueryExecutor;
import com.dwl.common.result.PageResult;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.test_management.mapper.dataset.CaseDataSetRelationMapper;
import com.dwl.dao.test_management.mapper.dataset.TestDataSetMapper;
import com.dwl.dao.test_management.mapper.link.BusinessLinkMapper;
import com.dwl.dao.test_management.mapper.link.CaseLinkRelationMapper;
import com.dwl.dao.test_management.mapper.tag.CaseTagMapper;
import com.dwl.dao.test_management.mapper.tag.CaseTagRelationMapper;
import com.dwl.dao.test_management.mapper.testcase.TestCaseMapper;
import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import com.dwl.model.domain.test_management.aggregate.CaseTag;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.aggregate.TestDataSet;
import com.dwl.model.domain.test_management.entity.CaseDataSetRelation;
import com.dwl.model.domain.test_management.entity.CaseLinkRelation;
import com.dwl.model.domain.test_management.entity.CaseTagRelation;
import com.dwl.service.test_management.application.assembler.TestCaseVoAssembler;
import com.dwl.service.test_management.application.query.TestCasePageQuery;
import com.dwl.service.test_management.application.vo.testcase.TestCaseVO;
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
 * 测试用例分页查询处理器
 * <p>
 * CQRS 读操作，直接使用本域 Mapper 组装 VO，不经过领域模型；
 * 标签与链路按当页用例 ID 批量读取，避免逐行查询
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        测试用例分页查询处理器
        
        CQRS 读操作，直接使用本域 Mapper 组装 VO，不经过领域模型；标签与链路按当页用例 ID 批量读取，避免逐行查询
        """)
public class TestCasePageQueryHandler {

    private final TestCaseMapper testCaseMapper;
    private final CaseTagRelationMapper caseTagRelationMapper;
    private final CaseLinkRelationMapper caseLinkRelationMapper;
    private final CaseTagMapper caseTagMapper;
    private final BusinessLinkMapper businessLinkMapper;
    private final CaseDataSetRelationMapper caseDataSetRelationMapper;
    private final TestDataSetMapper testDataSetMapper;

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
     * 批量填充当页用例的标签与链路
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

        // 1. 按用例分组标签关联，组内保持关联创建顺序
        Map<Long, List<Long>> tagIdsByCase = caseTagRelationMapper.selectList(
                        new LambdaQueryWrapper<CaseTagRelation>()
                                .in(CaseTagRelation::getCaseId, caseIds)
                                .orderByAsc(CaseTagRelation::getId))
                .stream()
                .collect(Collectors.groupingBy(CaseTagRelation::getCaseId,
                        Collectors.mapping(CaseTagRelation::getTagId, Collectors.toList())));
        Map<Long, CaseTag> tagById = loadTags(tagIdsByCase);
        tagIdsByCase.forEach((caseId, tagIds) -> {
            TestCaseVO vo = voById.get(caseId);
            if (Objects.nonNull(vo)) {
                vo.setTags(TestCaseVoAssembler.toTagBriefVOs(
                        tagIds.stream().map(tagById::get).filter(Objects::nonNull).toList()));
            }
        });

        // 2. 按用例分组链路关联，组内保持关联创建顺序
        Map<Long, List<Long>> linkIdsByCase = caseLinkRelationMapper.selectList(
                        new LambdaQueryWrapper<CaseLinkRelation>()
                                .in(CaseLinkRelation::getCaseId, caseIds)
                                .orderByAsc(CaseLinkRelation::getId))
                .stream()
                .collect(Collectors.groupingBy(CaseLinkRelation::getCaseId,
                        Collectors.mapping(CaseLinkRelation::getLinkId, Collectors.toList())));
        Map<Long, BusinessLink> linkById = loadLinks(linkIdsByCase);
        linkIdsByCase.forEach((caseId, linkIds) -> {
            TestCaseVO vo = voById.get(caseId);
            if (Objects.nonNull(vo)) {
                vo.setLinks(TestCaseVoAssembler.toLinkBriefVOs(
                        linkIds.stream().map(linkById::get).filter(Objects::nonNull).toList()));
            }
        });

        // 3. 按用例分组数据集关联，组内保持关联创建顺序
        Map<Long, List<Long>> dataSetIdsByCase = caseDataSetRelationMapper.selectList(
                        new LambdaQueryWrapper<CaseDataSetRelation>()
                                .in(CaseDataSetRelation::getCaseId, caseIds)
                                .orderByAsc(CaseDataSetRelation::getId))
                .stream()
                .collect(Collectors.groupingBy(CaseDataSetRelation::getCaseId,
                        Collectors.mapping(CaseDataSetRelation::getDataSetId, Collectors.toList())));
        Map<Long, TestDataSet> dataSetById = loadDataSets(dataSetIdsByCase);
        dataSetIdsByCase.forEach((caseId, dataSetIds) -> {
            TestCaseVO vo = voById.get(caseId);
            if (Objects.nonNull(vo)) {
                vo.setDataSets(TestCaseVoAssembler.toDataSetBriefVOs(
                        dataSetIds.stream().map(dataSetById::get).filter(Objects::nonNull).toList()));
            }
        });

        // 4. 未绑定任何标签、链路或数据集的用例返回空列表，便于前端统一渲染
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

    /**
     * 批量加载标签
     *
     * @param tagIdsByCase 按用例分组的标签 ID
     * @return 标签 ID 到标签的映射
     */
    private Map<Long, CaseTag> loadTags(Map<Long, List<Long>> tagIdsByCase) {
        List<Long> tagIds = tagIdsByCase.values().stream().flatMap(List::stream).distinct().toList();
        if (tagIds.isEmpty()) {
            return Map.of();
        }
        return caseTagMapper.selectByIds(tagIds).stream()
                .collect(Collectors.toMap(CaseTag::getId, Function.identity()));
    }

    /**
     * 批量加载链路
     *
     * @param linkIdsByCase 按用例分组的链路 ID
     * @return 链路 ID 到链路的映射
     */
    private Map<Long, BusinessLink> loadLinks(Map<Long, List<Long>> linkIdsByCase) {
        List<Long> linkIds = linkIdsByCase.values().stream().flatMap(List::stream).distinct().toList();
        if (linkIds.isEmpty()) {
            return Map.of();
        }
        return businessLinkMapper.selectByIds(linkIds).stream()
                .collect(Collectors.toMap(BusinessLink::getId, Function.identity()));
    }

    /**
     * 批量加载测试数据集
     *
     * @param dataSetIdsByCase 按用例分组的数据集 ID
     * @return 数据集 ID 到数据集的映射
     */
    private Map<Long, TestDataSet> loadDataSets(Map<Long, List<Long>> dataSetIdsByCase) {
        List<Long> dataSetIds = dataSetIdsByCase.values().stream().flatMap(List::stream).distinct().toList();
        if (dataSetIds.isEmpty()) {
            return Map.of();
        }
        return testDataSetMapper.selectByIds(dataSetIds).stream()
                .collect(Collectors.toMap(TestDataSet::getId, Function.identity()));
    }
}
