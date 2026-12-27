package com.dwl.service.test_management.application.handler.testcase.detail;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.test_management.mapper.dataset.CaseDataSetRelationMapper;
import com.dwl.dao.test_management.mapper.dataset.TestDataSetMapper;
import com.dwl.model.domain.test_management.aggregate.TestDataSet;
import com.dwl.model.domain.test_management.entity.CaseDataSetRelation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 用例测试数据集加载器
 * <p>
 * 按关联顺序读取测试数据集并回填实体，支持单用例详情与当页用例批量查询
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CaseDataSetLoader {

    /** 协作依赖：{@link CaseDataSetRelationMapper} */
    private final CaseDataSetRelationMapper caseDataSetRelationMapper;
    /** 协作依赖：{@link TestDataSetMapper} */
    private final TestDataSetMapper testDataSetMapper;

    /**
     * 按关联顺序返回测试数据集
     *
     * @param caseId 用例 ID
     * @return 数据集列表
     */
    public List<TestDataSet> loadDataSets(Long caseId) {
        return loadDataSetsByCase(List.of(caseId)).getOrDefault(caseId, List.of());
    }

    /**
     * 批量按关联顺序加载用例测试数据集
     *
     * @param caseIds 用例 ID 集合
     * @return 用例 ID 到数据集列表的映射，仅包含存在数据集关联的用例
     */
    public Map<Long, List<TestDataSet>> loadDataSetsByCase(Collection<Long> caseIds) {
        Map<Long, List<Long>> dataSetIdsByCase = caseDataSetRelationMapper.selectList(
                        new LambdaQueryWrapper<CaseDataSetRelation>()
                                .in(CaseDataSetRelation::getCaseId, caseIds)
                                .orderByAsc(CaseDataSetRelation::getId))
                .stream()
                .collect(Collectors.groupingBy(CaseDataSetRelation::getCaseId,
                        Collectors.mapping(CaseDataSetRelation::getDataSetId, Collectors.toList())));
        if (dataSetIdsByCase.isEmpty()) {
            return Map.of();
        }
        List<Long> dataSetIds = dataSetIdsByCase.values().stream().flatMap(List::stream).distinct().toList();
        Map<Long, TestDataSet> dataSetById = testDataSetMapper.selectByIds(dataSetIds).stream()
                .collect(Collectors.toMap(TestDataSet::getId, Function.identity()));
        return dataSetIdsByCase.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().stream()
                        .map(dataSetById::get).filter(Objects::nonNull).toList()));
    }
}