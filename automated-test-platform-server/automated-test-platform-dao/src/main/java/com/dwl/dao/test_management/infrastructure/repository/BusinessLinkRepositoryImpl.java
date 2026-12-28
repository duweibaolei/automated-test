package com.dwl.dao.test_management.infrastructure.repository;

import com.dwl.dao.common.repository.MyBatisAggregateRepository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.test_management.mapper.link.BusinessLinkMapper;
import com.dwl.dao.test_management.mapper.link.LinkNodeMapper;
import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import com.dwl.model.domain.test_management.entity.LinkNode;
import com.dwl.model.domain.test_management.repository.BusinessLinkRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

import static com.dwl.common.constant.common.BizNoConstant.SEQUENCE_FORMAT;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.LINK_NO_PREFIX;

/**
 * 业务链路仓储实现
 * <p>
 * 基础设施层，实现领域层的 BusinessLinkRepository；保存聚合根时同步插入新增的链路节点，查询时按 node_order 升序回填节点列表。
 *
 * @Author ByDWL
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class BusinessLinkRepositoryImpl extends MyBatisAggregateRepository<BusinessLink, Long, BusinessLinkMapper> implements BusinessLinkRepository {

    /** 协作依赖：{@link BusinessLinkMapper} */
    private final BusinessLinkMapper businessLinkMapper;
    /** 协作依赖：{@link LinkNodeMapper} */
    private final LinkNodeMapper linkNodeMapper;

    /**
     * 根据 ID 查找业务链路
     *
     * @param id 链路 ID
     * @return 业务链路，未找到返回 null
     */

    /**
     * 查询全部业务链路（按创建时间倒序，含节点）
     *
     * @return 业务链路列表
     */
    @Override
    public List<BusinessLink> findAll() {
        List<BusinessLink> links = businessLinkMapper.selectList(
                new LambdaQueryWrapper<BusinessLink>().orderByDesc(BusinessLink::getCreatedAt));
        if (Objects.isNull(links) || links.isEmpty()) {
            return List.of();
        }
        List<Long> linkIds = links.stream().map(BusinessLink::getId).toList();
        List<LinkNode> nodes = linkNodeMapper.selectList(new LambdaQueryWrapper<LinkNode>()
                .in(LinkNode::getLinkId, linkIds)
                .orderByAsc(LinkNode::getNodeOrder));
        Map<Long, List<LinkNode>> grouped = nodes.stream()
                .collect(Collectors.groupingBy(LinkNode::getLinkId));
        for (BusinessLink link : links) {
            link.setNodes(new ArrayList<>(grouped.getOrDefault(link.getId(), List.of())));
        }
        return links;
    }

    /**
     * 保存业务链路（新增或更新，含新增的节点）
     *
     * @param businessLink 业务链路聚合根
     * @return 保存后的业务链路
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public BusinessLink save(BusinessLink businessLink) {
        if (!businessLinkMapper.insertOrUpdate(businessLink)) {
            throw new BusinessException(ErrorCode.BUSINESS_LINK_NOT_FOUND);
        }
        for (LinkNode node : businessLink.getNodes()) {
            if (Objects.isNull(node.getId())) {
                node.setLinkId(businessLink.getId());
                linkNodeMapper.insert(node);
            }
        }
        return businessLink;
    }

    /**
     * 根据 ID 删除业务链路（逻辑删除，同时逻辑删除其节点）
     *
     * @param id 链路 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        linkNodeMapper.delete(new LambdaQueryWrapper<LinkNode>().eq(LinkNode::getLinkId, id));
        businessLinkMapper.deleteById(id);
    }

    /**
     * 判断业务链路是否存在
     *
     * @param id 链路 ID
     * @return 存在返回 true
     */

    /**
     * 判断链路编号是否存在
     *
     * @param linkNo 链路编号
     * @return 存在返回 true
     */
    @Override
    public boolean existsByLinkNo(String linkNo) {
        Long count = businessLinkMapper.selectCount(
                new LambdaQueryWrapper<BusinessLink>().eq(BusinessLink::getLinkNo, linkNo));
        return Objects.nonNull(count) && count > 0;
    }

    /**
     * 按来源变更分析 ID 查询业务链路
     *
     * @param analysisId 变更分析 ID
     * @return 业务链路，未找到返回 null
     */
    @Override
    public BusinessLink findByAnalysisId(Long analysisId) {
        if (Objects.isNull(analysisId)) {
            return null;
        }
        return businessLinkMapper.selectOne(new LambdaQueryWrapper<BusinessLink>()
                .eq(BusinessLink::getAnalysisId, analysisId)
                .last("LIMIT 1"));
    }

    /**
     * 生成下一个链路编号
     *
     * @return 形如 BL-0001 的链路编号
     */
    @Override
    public String nextLinkNo() {
        Long maxNumber = businessLinkMapper.selectMaxLinkNoNumber(LINK_NO_PREFIX);
        long nextNumber = (Objects.isNull(maxNumber) ? 0L : maxNumber) + 1L;
        return LINK_NO_PREFIX + String.format(SEQUENCE_FORMAT, nextNumber);
    }

    /**
     * 按节点键同步链路节点
     * <p>
     * 已存在的节点键更新顺序、名称与断言规则，新的节点键插入，本轮未出现的旧节点逻辑删除；重复的节点键只保留第一条。
     *
     * @param linkId 链路 ID
     * @param nodes  目标节点列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replaceNodes(Long linkId, List<LinkNode> nodes) {
        List<LinkNode> existing = linkNodeMapper.selectList(
                new LambdaQueryWrapper<LinkNode>().eq(LinkNode::getLinkId, linkId));
        Map<String, LinkNode> existingByKey = existing.stream()
                .collect(Collectors.toMap(this::nodeKey, node -> node, (left, right) -> left));
        Set<String> keptKeys = new HashSet<>();
        if (Objects.nonNull(nodes)) {
            for (LinkNode node : nodes) {
                if (Objects.isNull(node)) {
                    continue;
                }
                String key = nodeKey(node);
                if (!keptKeys.add(key)) {
                    continue;
                }
                node.setLinkId(linkId);
                LinkNode row = existingByKey.get(key);
                if (Objects.isNull(row)) {
                    linkNodeMapper.insert(node);
                    continue;
                }
                boolean changed = !Objects.equals(row.getNodeOrder(), node.getNodeOrder())
                        || !Objects.equals(row.getNodeName(), node.getNodeName())
                        || !Objects.equals(row.getAssertRule(), node.getAssertRule());
                if (changed) {
                    row.setNodeOrder(node.getNodeOrder());
                    row.setNodeName(node.getNodeName());
                    row.setAssertRule(node.getAssertRule());
                    linkNodeMapper.updateById(row);
                }
            }
        }
        for (LinkNode row : existing) {
            if (!keptKeys.contains(nodeKey(row))) {
                linkNodeMapper.deleteById(row.getId());
            }
        }
    }

    /**
     * 生成节点键：节点类型 + 节点标识
     *
     * @param node 链路节点
     * @return 节点键
     */
    private String nodeKey(LinkNode node) {
        return node.getNodeType() + "|" + node.getNodeIdentifier();
    }

    /**
     * 获取 MyBatis-Plus 映射器
     *
     * @return BusinessLinkMapper 映射器
     */
    @Override
    protected BusinessLinkMapper mapper() {
        return businessLinkMapper;
    }
}
