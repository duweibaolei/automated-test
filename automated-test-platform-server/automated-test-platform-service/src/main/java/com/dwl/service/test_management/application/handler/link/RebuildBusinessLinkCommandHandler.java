package com.dwl.service.test_management.application.handler.link;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import com.dwl.model.domain.test_management.entity.LinkNode;
import com.dwl.model.domain.test_management.port.AffectedScopeQueryPort;
import com.dwl.model.domain.test_management.port.AffectedScopeSnapshot;
import com.dwl.model.domain.test_management.policy.BusinessLinkNodePolicy;
import com.dwl.model.domain.test_management.repository.BusinessLinkRepository;
import com.dwl.service.test_management.application.command.link.RebuildBusinessLinkCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 重建业务链路命令处理器
 * <p>
 * 按变更分析的影响范围重建链路节点：节点生成与归一化规则见 BusinessLinkNodePolicy，
 * 以「节点类型 + 节点标识」为键同步，没有可用影响范围时跳过
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RebuildBusinessLinkCommandHandler {

    /** 协作依赖：{@link BusinessLinkRepository} */
    private final BusinessLinkRepository businessLinkRepository;

    /** 协作依赖：{@link AffectedScopeQueryPort} */
    private final AffectedScopeQueryPort affectedScopeQueryPort;

    /**
     * 处理重建业务链路命令
     *
     * @param command 重建命令
     * @return 同步后的节点数量
     */
    @Transactional(rollbackFor = Exception.class)
    public int handle(RebuildBusinessLinkCommand command) {
        if (Objects.isNull(command) || Objects.isNull(command.getLinkId()) || Objects.isNull(command.getAnalysisId())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }
        BusinessLink businessLink = businessLinkRepository.findById(command.getLinkId());
        if (Objects.isNull(businessLink)) {
            throw new BusinessException(ErrorCode.BUSINESS_LINK_NOT_FOUND);
        }

        List<AffectedScopeSnapshot> scopes = affectedScopeQueryPort.findScopeSnapshots(command.getAnalysisId());
        List<LinkNode> nodes = BusinessLinkNodePolicy.buildNodes(businessLink.getId(), scopes);
        if (nodes.isEmpty()) {
            log.warn("跳过业务链路重建：没有可用的受影响范围，linkId={}，analysisId={}",
                    businessLink.getId(), command.getAnalysisId());
            return 0;
        }
        businessLinkRepository.replaceNodes(businessLink.getId(), nodes);
        log.info("业务链路重建完成：linkId={}，analysisId={}，nodes={}",
                businessLink.getId(), command.getAnalysisId(), nodes.size());
        return nodes.size();
    }
}
