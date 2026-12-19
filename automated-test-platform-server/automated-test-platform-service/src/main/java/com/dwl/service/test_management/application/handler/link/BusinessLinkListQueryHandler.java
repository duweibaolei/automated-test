package com.dwl.service.test_management.application.handler.link;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.test_management.mapper.link.BusinessLinkMapper;
import com.dwl.dao.test_management.mapper.link.CaseLinkRelationMapper;
import com.dwl.dao.test_management.mapper.link.LinkNodeMapper;
import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import com.dwl.model.domain.test_management.entity.CaseLinkRelation;
import com.dwl.model.domain.test_management.entity.LinkNode;
import com.dwl.service.test_management.application.assembler.BusinessLinkVoAssembler;
import com.dwl.service.test_management.application.vo.link.BusinessLinkVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 业务链路列表查询处理器
 * <p>
 * CQRS 读操作，直接使用本域 Mapper 组装 VO，不经过领域模型
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        业务链路列表查询处理器
        
        CQRS 读操作，直接使用本域 Mapper 组装 VO，不经过领域模型
        """)
public class BusinessLinkListQueryHandler {

    private final BusinessLinkMapper businessLinkMapper;
    private final LinkNodeMapper linkNodeMapper;
    private final CaseLinkRelationMapper caseLinkRelationMapper;

    /**
     * 处理业务链路列表查询
     *
     * @return 业务链路列表
     */
    public List<BusinessLinkVO> handle() {
        // 1. 查询链路 (按创建时间倒序)
        List<BusinessLink> links = businessLinkMapper.selectList(
                new LambdaQueryWrapper<BusinessLink>().orderByDesc(BusinessLink::getCreatedAt));
        if (Objects.isNull(links) || links.isEmpty()) {
            return List.of();
        }

        // 2. 批量加载节点并按 node_order 升序分组
        List<Long> linkIds = links.stream().map(BusinessLink::getId).toList();
        List<LinkNode> nodes = linkNodeMapper.selectList(new LambdaQueryWrapper<LinkNode>()
                .in(LinkNode::getLinkId, linkIds)
                .orderByAsc(LinkNode::getNodeOrder));
        Map<Long, List<LinkNode>> nodeGroups = nodes.stream()
                .collect(Collectors.groupingBy(LinkNode::getLinkId));

        // 3. 组装 VO, 并统计关联用例数
        return links.stream()
                .map(link -> BusinessLinkVoAssembler.toVO(link,
                        nodeGroups.getOrDefault(link.getId(), List.of()),
                        countCases(link.getId())))
                .toList();
    }

    /**
     * 统计链路的关联用例数
     *
     * @param linkId 链路 ID
     * @return 未删除的关联行数
     */
    private int countCases(Long linkId) {
        Long count = caseLinkRelationMapper.selectCount(
                new LambdaQueryWrapper<CaseLinkRelation>().eq(CaseLinkRelation::getLinkId, linkId));
        return Objects.isNull(count) ? 0 : count.intValue();
    }
}
