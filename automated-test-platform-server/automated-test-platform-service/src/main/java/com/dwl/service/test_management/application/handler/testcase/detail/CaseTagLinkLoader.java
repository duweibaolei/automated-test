package com.dwl.service.test_management.application.handler.testcase.detail;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.test_management.mapper.link.BusinessLinkMapper;
import com.dwl.dao.test_management.mapper.link.CaseLinkRelationMapper;
import com.dwl.dao.test_management.mapper.tag.CaseTagMapper;
import com.dwl.dao.test_management.mapper.tag.CaseTagRelationMapper;
import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import com.dwl.model.domain.test_management.aggregate.CaseTag;
import com.dwl.model.domain.test_management.entity.CaseLinkRelation;
import com.dwl.model.domain.test_management.entity.CaseTagRelation;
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
 * 用例标签与业务链路加载器
 * <p>
 * 按关联顺序读取标签和链路并回填实体，支持单用例详情与当页用例批量查询
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CaseTagLinkLoader {

    /** 协作依赖：{@link CaseTagRelationMapper} */
    private final CaseTagRelationMapper caseTagRelationMapper;
    /** 协作依赖：{@link CaseLinkRelationMapper} */
    private final CaseLinkRelationMapper caseLinkRelationMapper;
    /** 协作依赖：{@link CaseTagMapper} */
    private final CaseTagMapper caseTagMapper;
    /** 协作依赖：{@link BusinessLinkMapper} */
    private final BusinessLinkMapper businessLinkMapper;

    /**
     * 按关联顺序返回标签
     *
     * @param caseId 用例 ID
     * @return 标签列表
     */
    public List<CaseTag> loadTags(Long caseId) {
        return loadTagsByCase(List.of(caseId)).getOrDefault(caseId, List.of());
    }

    /**
     * 按关联顺序返回业务链路
     *
     * @param caseId 用例 ID
     * @return 链路列表
     */
    public List<BusinessLink> loadLinks(Long caseId) {
        return loadLinksByCase(List.of(caseId)).getOrDefault(caseId, List.of());
    }

    /**
     * 批量按关联顺序加载用例标签
     *
     * @param caseIds 用例 ID 集合
     * @return 用例 ID 到标签列表的映射，仅包含存在标签关联的用例
     */
    public Map<Long, List<CaseTag>> loadTagsByCase(Collection<Long> caseIds) {
        Map<Long, List<Long>> tagIdsByCase = caseTagRelationMapper.selectList(
                        new LambdaQueryWrapper<CaseTagRelation>()
                                .in(CaseTagRelation::getCaseId, caseIds)
                                .orderByAsc(CaseTagRelation::getId))
                .stream()
                .collect(Collectors.groupingBy(CaseTagRelation::getCaseId,
                        Collectors.mapping(CaseTagRelation::getTagId, Collectors.toList())));
        if (tagIdsByCase.isEmpty()) {
            return Map.of();
        }
        List<Long> tagIds = tagIdsByCase.values().stream().flatMap(List::stream).distinct().toList();
        Map<Long, CaseTag> tagById = caseTagMapper.selectByIds(tagIds).stream()
                .collect(Collectors.toMap(CaseTag::getId, Function.identity()));
        return tagIdsByCase.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().stream()
                        .map(tagById::get).filter(Objects::nonNull).toList()));
    }

    /**
     * 批量按关联顺序加载业务链路
     *
     * @param caseIds 用例 ID 集合
     * @return 用例 ID 到链路列表的映射，仅包含存在链路关联的用例
     */
    public Map<Long, List<BusinessLink>> loadLinksByCase(Collection<Long> caseIds) {
        Map<Long, List<Long>> linkIdsByCase = caseLinkRelationMapper.selectList(
                        new LambdaQueryWrapper<CaseLinkRelation>()
                                .in(CaseLinkRelation::getCaseId, caseIds)
                                .orderByAsc(CaseLinkRelation::getId))
                .stream()
                .collect(Collectors.groupingBy(CaseLinkRelation::getCaseId,
                        Collectors.mapping(CaseLinkRelation::getLinkId, Collectors.toList())));
        if (linkIdsByCase.isEmpty()) {
            return Map.of();
        }
        List<Long> linkIds = linkIdsByCase.values().stream().flatMap(List::stream).distinct().toList();
        Map<Long, BusinessLink> linkById = businessLinkMapper.selectByIds(linkIds).stream()
                .collect(Collectors.toMap(BusinessLink::getId, Function.identity()));
        return linkIdsByCase.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().stream()
                        .map(linkById::get).filter(Objects::nonNull).toList()));
    }
}