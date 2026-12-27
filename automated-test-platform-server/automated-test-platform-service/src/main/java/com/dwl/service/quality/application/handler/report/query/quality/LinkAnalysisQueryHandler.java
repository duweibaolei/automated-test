package com.dwl.service.quality.application.handler.report.query.quality;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.quality.report.LinkAnalysisStatus;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.dao.quality.mapper.LinkNodeQualityStatMapper;
import com.dwl.dao.quality.mapper.LinkQualityStatMapper;
import com.dwl.dao.quality.mapper.TestReportMapper;
import com.dwl.model.domain.quality.entity.LinkNodeQualityStat;
import com.dwl.model.domain.quality.entity.LinkQualityStat;
import com.dwl.service.quality.application.vo.LinkAnalysisResultVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.dwl.common.constant.quality.QualityConstant.LINK_HEALTHY_THRESHOLD;
import static com.dwl.common.constant.quality.QualityConstant.LINK_RISK_THRESHOLD;

/**
 * 链路分析查询处理器
 * <p>
 * CQRS 读操作；直接读取质量域的链路与节点统计表，不在查询时从执行结果临时计算
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LinkAnalysisQueryHandler {

    /** 协作依赖：{@link TestReportMapper} */
    private final TestReportMapper testReportMapper;
    /** 协作依赖：{@link LinkQualityStatMapper} */
    private final LinkQualityStatMapper linkQualityStatMapper;
    /** 协作依赖：{@link LinkNodeQualityStatMapper} */
    private final LinkNodeQualityStatMapper linkNodeQualityStatMapper;

    /**
     * 处理链路分析查询
     *
     * @param reportId 报告 ID
     * @return 链路分析结果
     */
    public LinkAnalysisResultVO handle(Long reportId) {
        if (Objects.isNull(testReportMapper.selectById(reportId))) {
            throw new BusinessException(ErrorCode.REPORT_NOT_FOUND);
        }
        List<LinkQualityStat> links = linkQualityStatMapper.selectList(
                new LambdaQueryWrapper<LinkQualityStat>()
                        .eq(LinkQualityStat::getReportId, reportId)
                        .orderByDesc(LinkQualityStat::getPassRate));
        int healthy = 0;
        int risk = 0;
        int abnormal = 0;
        for (LinkQualityStat link : links) {
            BigDecimal passRate = link.getPassRate();
            if (Objects.isNull(passRate) || passRate.compareTo(LINK_RISK_THRESHOLD) < 0) {
                abnormal++;
            } else if (passRate.compareTo(LINK_HEALTHY_THRESHOLD) >= 0) {
                healthy++;
            } else {
                risk++;
            }
        }
        LinkAnalysisResultVO.LinkOverview overview = LinkAnalysisResultVO.LinkOverview.builder()
                .total(links.size()).healthy(healthy).risk(risk).abnormal(abnormal).build();
        if (links.isEmpty()) {
            return LinkAnalysisResultVO.builder().items(List.of()).overview(overview).build();
        }
        Map<Long, List<LinkNodeQualityStat>> nodesByLink = linkNodeQualityStatMapper.selectList(
                        new LambdaQueryWrapper<LinkNodeQualityStat>()
                                .eq(LinkNodeQualityStat::getReportId, reportId)
                                .orderByAsc(LinkNodeQualityStat::getNodeOrder))
                .stream()
                .collect(Collectors.groupingBy(LinkNodeQualityStat::getLinkId));

        List<LinkAnalysisResultVO.LinkItem> items = links.stream().map(link -> {
            List<LinkAnalysisResultVO.LinkNodeItem> nodes = nodesByLink
                    .getOrDefault(link.getLinkId(), List.of()).stream()
                    .map(node -> LinkAnalysisResultVO.LinkNodeItem.builder()
                            .name(node.getNodeName()).type(node.getNodeType())
                            .passRate(node.getPassRate()).status(status(node.getPassRate()))
                            .caseCount(node.getExecutedCases())
                            .build())
                    .toList();
            return BeanCopyUtils.copy(link, LinkAnalysisResultVO.LinkItem.class, (source, target) -> {
                target.setId(source.getLinkId());
                target.setNodes(nodes);
            });
        }).toList();
        return LinkAnalysisResultVO.builder().items(items).overview(overview).build();
    }

    /**
     * 计算节点状态
     *
     * @param passRate 通过率
     * @return 状态
     */
    private String status(BigDecimal passRate) {
        if (Objects.isNull(passRate)) {
            return LinkAnalysisStatus.FAILED.getCode();
        }
        if (passRate.compareTo(LINK_HEALTHY_THRESHOLD) >= 0) {
            return LinkAnalysisStatus.PASSED.getCode();
        }
        return passRate.compareTo(LINK_RISK_THRESHOLD) >= 0 ? LinkAnalysisStatus.WARNING.getCode() : LinkAnalysisStatus.FAILED.getCode();
    }
}
