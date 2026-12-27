package com.dwl.service.test_management.application.handler.changeanalysis;

import com.dwl.common.enums.SourceType;
import com.dwl.model.domain.code_analysis.port.AffectedCaseSelectionPort;
import com.dwl.model.domain.code_analysis.port.auto.ChangeBusinessLinkGenerationPort;
import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import com.dwl.model.domain.test_management.entity.LinkNode;
import com.dwl.model.domain.test_management.port.AffectedScopeQueryPort;
import com.dwl.model.domain.test_management.port.AffectedScopeSnapshot;
import com.dwl.model.domain.test_management.policy.BusinessLinkNodePolicy;
import com.dwl.model.domain.test_management.repository.BusinessLinkRepository;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.AUTO_LINK_DESCRIPTION_PREFIX;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.AUTO_LINK_NAME_PREFIX;

/**
 * 变更分析业务链路自动生成处理器
 * <p>
 * 实现模型层 ChangeBusinessLinkGenerationPort：按 analysisId 幂等，已存在来源链路时直接返回；
 * 否则读取影响范围生成节点、创建 auto 来源链路并绑定圈选用例，没有可用节点时不创建链路
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChangeBusinessLinkGenerationHandler implements ChangeBusinessLinkGenerationPort {

    /** 协作依赖：{@link BusinessLinkRepository} */
    private final BusinessLinkRepository businessLinkRepository;
    /** 协作依赖：{@link AffectedScopeQueryPort} */
    private final AffectedScopeQueryPort affectedScopeQueryPort;
    /** 协作依赖：{@link AffectedCaseSelectionPort} */
    private final AffectedCaseSelectionPort affectedCaseSelectionPort;
    /** 协作依赖：{@link TestCaseRepository} */
    private final TestCaseRepository testCaseRepository;

    /**
     * 按变更分析自动生成业务链路
     *
     * @param analysisId 分析 ID
     * @return 业务链路 ID；已存在时返回已有链路 ID，无可用影响范围时返回 null
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long generateForAnalysis(Long analysisId) {
        if (Objects.isNull(analysisId)) {
            log.warn("跳过自动生成业务链路：缺少 analysisId");
            return null;
        }
        BusinessLink existing = businessLinkRepository.findByAnalysisId(analysisId);
        if (Objects.nonNull(existing)) {
            log.info("业务链路已存在，跳过生成：analysisId={}，linkId={}", analysisId, existing.getId());
            return existing.getId();
        }
        List<AffectedScopeSnapshot> scopes = affectedScopeQueryPort.findScopeSnapshots(analysisId);
        List<LinkNode> nodes = BusinessLinkNodePolicy.buildNodes(null, scopes);
        if (nodes.isEmpty()) {
            log.warn("跳过自动生成业务链路：没有可用的受影响范围，analysisId={}", analysisId);
            return null;
        }
        String linkNo = businessLinkRepository.nextLinkNo();
        String description = AUTO_LINK_DESCRIPTION_PREFIX + analysisId + "，节点数：" + nodes.size();
        BusinessLink businessLink = BusinessLink.createFromAnalysis(linkNo, AUTO_LINK_NAME_PREFIX + analysisId,
                description, SourceType.AUTO.getCode(), analysisId, null);
        for (LinkNode node : nodes) {
            businessLink.addNode(node.getNodeOrder(), node.getNodeType(), node.getNodeName(),
                    node.getNodeIdentifier(), node.getAssertRule());
        }
        businessLinkRepository.save(businessLink);
        int bound = bindCases(analysisId, businessLink.getId());
        log.info("业务链路自动生成完成：analysisId={}，linkId={}，linkNo={}，nodes={}，cases={}",
                analysisId, businessLink.getId(), linkNo, nodes.size(), bound);
        return businessLink.getId();
    }

    /**
     * 绑定分析圈选出的用例到新链路
     *
     * @param analysisId 分析 ID
     * @param linkId     链路 ID
     * @return 绑定的用例数量
     */
    private int bindCases(Long analysisId, Long linkId) {
        List<Long> caseIds = affectedCaseSelectionPort.findSelectedCaseIds(analysisId);
        if (Objects.isNull(caseIds) || caseIds.isEmpty()) {
            return 0;
        }
        int bound = 0;
        for (Long caseId : caseIds) {
            if (Objects.isNull(caseId)) {
                continue;
            }
            testCaseRepository.addLinkRelations(caseId, List.of(linkId));
            bound++;
        }
        return bound;
    }
}
