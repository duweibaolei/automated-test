package com.dwl.dao.quality.infrastructure.acl.source;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.test_management.mapper.link.BusinessLinkMapper;
import com.dwl.dao.test_management.mapper.link.CaseLinkRelationMapper;
import com.dwl.dao.test_management.mapper.link.LinkNodeMapper;
import com.dwl.dao.test_management.mapper.testcase.scope.CaseScopeRelationMapper;
import com.dwl.model.domain.quality.port.LinkNodeTargetSnapshot;
import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import com.dwl.model.domain.test_management.entity.CaseLinkRelation;
import com.dwl.model.domain.test_management.entity.CaseScopeRelation;
import com.dwl.model.domain.test_management.entity.LinkNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;

import static com.dwl.common.constant.common.ScopeConstant.PATH_WILDCARD;

/**
 * 报告链路覆盖数据源读取器
 * <p>
 * 读取用例与链路、节点、覆盖规则的关联，组装链路节点目标快照。
 *
 * @Author ByDWL
 */
@Repository
@RequiredArgsConstructor
public class LinkSourceReader {

    /** 协作依赖：{@link BusinessLinkMapper} */
    private final BusinessLinkMapper businessLinkMapper;
    /** 协作依赖：{@link LinkNodeMapper} */
    private final LinkNodeMapper linkNodeMapper;
    /** 协作依赖：{@link CaseLinkRelationMapper} */
    private final CaseLinkRelationMapper caseLinkRelationMapper;
    /** 协作依赖：{@link CaseScopeRelationMapper} */
    private final CaseScopeRelationMapper caseScopeRelationMapper;

    /**
     * 查询覆盖链路的节点目标
     * <p>
     * 用例与链路通过 case_link_relation 关联，用例与节点通过 case_scope_relation 的范围规则与节点类型和标识匹配关联；同一节点与用例只保留一条。
     *
     * @param caseIds 用例 ID 集合
     * @return 节点目标快照列表
     */
    public List<LinkNodeTargetSnapshot> findLinkNodeTargets(Collection<Long> caseIds) {
        if (Objects.isNull(caseIds) || caseIds.isEmpty()) {
            return List.of();
        }
        List<CaseLinkRelation> relations = caseLinkRelationMapper.selectList(
                new LambdaQueryWrapper<CaseLinkRelation>().in(CaseLinkRelation::getCaseId, caseIds));
        if (relations.isEmpty()) {
            return List.of();
        }
        Map<Long, Set<Long>> casesByLink = groupCasesByLink(relations);
        if (casesByLink.isEmpty()) {
            return List.of();
        }
        Map<Long, BusinessLink> linkMap = businessLinkMapper.selectByIds(casesByLink.keySet()).stream()
                .collect(Collectors.toMap(BusinessLink::getId, link -> link, (existing, ignored) -> existing));
        List<LinkNode> nodes = linkNodeMapper.selectList(new LambdaQueryWrapper<LinkNode>()
                .in(LinkNode::getLinkId, casesByLink.keySet())
                .orderByAsc(LinkNode::getNodeOrder));
        List<CaseScopeRelation> rules = caseScopeRelationMapper.selectList(
                new LambdaQueryWrapper<CaseScopeRelation>().in(CaseScopeRelation::getCaseId, caseIds));

        List<LinkNodeTargetSnapshot> targets = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (LinkNode node : nodes) {
            BusinessLink link = linkMap.get(node.getLinkId());
            Set<Long> linkCases = casesByLink.get(node.getLinkId());
            if (Objects.isNull(link) || Objects.isNull(linkCases)) {
                continue;
            }
            for (CaseScopeRelation rule : rules) {
                if (!linkCases.contains(rule.getCaseId())
                        || !Objects.equals(rule.getScopeType(), node.getNodeType())
                        || !scopeMatches(rule.getScopePathPattern(), node.getNodeIdentifier())) {
                    continue;
                }
                if (!seen.add(node.getId() + ":" + rule.getCaseId())) {
                    continue;
                }
                targets.add(new LinkNodeTargetSnapshot(node.getLinkId(), link.getLinkNo(),
                        link.getLinkName(), node.getId(), node.getNodeOrder(), node.getNodeType(),
                        node.getNodeName(), node.getNodeIdentifier(), rule.getCaseId()));
            }
        }
        return targets;
    }

    /**
     * 按链路 ID 归并关联用例
     *
     * @param relations 用例与链路关联关系
     * @return 链路 ID 到用例 ID 集合的映射
     */
    private Map<Long, Set<Long>> groupCasesByLink(List<CaseLinkRelation> relations) {
        Map<Long, Set<Long>> casesByLink = new HashMap<>();
        for (CaseLinkRelation relation : relations) {
            if (Objects.isNull(relation.getLinkId()) || Objects.isNull(relation.getCaseId())) {
                continue;
            }
            casesByLink.computeIfAbsent(relation.getLinkId(), key -> new HashSet<>())
                    .add(relation.getCaseId());
        }
        return casesByLink;
    }

    /**
     * 判断用例范围规则是否覆盖节点标识
     *
     * @param pattern    范围路径模式，支持以 * 结尾的前缀
     * @param identifier 节点标识
     * @return true 表示覆盖
     */
    private boolean scopeMatches(String pattern, String identifier) {
        if (Objects.isNull(pattern) || pattern.isBlank() || Objects.isNull(identifier) || identifier.isBlank()) {
            return false;
        }
        String trimmed = pattern.trim();
        if (trimmed.endsWith(PATH_WILDCARD)) {
            return identifier.trim().startsWith(trimmed.substring(0, trimmed.length() - 1));
        }
        return identifier.trim().equals(trimmed);
    }
}