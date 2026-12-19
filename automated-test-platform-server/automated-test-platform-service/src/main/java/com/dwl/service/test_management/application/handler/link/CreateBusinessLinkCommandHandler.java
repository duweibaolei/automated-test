package com.dwl.service.test_management.application.handler.link;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.SourceType;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import com.dwl.model.domain.test_management.repository.BusinessLinkRepository;
import com.dwl.security.util.SecurityUtil;
import com.dwl.service.test_management.application.command.link.BusinessLinkCreateCommand;
import com.dwl.service.test_management.application.command.link.CreateLinkNodeCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 创建业务链路命令处理器
 * <p>
 * 流程：生成链路编号 -> 校验编号唯一 -> 聚合根工厂方法 -> 逐个添加节点 -> 仓储保存
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        创建业务链路命令处理器
        
        流程：生成链路编号 -> 校验编号唯一 -> 聚合根工厂方法 -> 逐个添加节点 -> 仓储保存
        """)
public class CreateBusinessLinkCommandHandler {

    private final BusinessLinkRepository businessLinkRepository;

    /**
     * 处理创建业务链路命令
     *
     * @param command 创建业务链路命令
     * @return 新链路 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handle(BusinessLinkCreateCommand command) {
        // 1. 生成编号并校验唯一
        String linkNo = businessLinkRepository.nextLinkNo();
        if (businessLinkRepository.existsByLinkNo(linkNo)) {
            throw new BusinessException(ErrorCode.LINK_NO_EXISTS);
        }

        // 2. 工厂方法创建聚合根
        String source = StringUtils.isNotNull(command.getSource())
                ? command.getSource() : SourceType.MANUAL.getCode();
        BusinessLink businessLink = BusinessLink.create(linkNo, command.getLinkName(),
                command.getDescription(), source, SecurityUtil.getCurrentUserId());

        // 3. 逐个添加节点
        if (Objects.nonNull(command.getNodes())) {
            for (CreateLinkNodeCommand node : command.getNodes()) {
                if (Objects.isNull(node)) {
                    continue;
                }
                businessLink.addNode(node.getNodeOrder(), node.getNodeType(), node.getNodeName(),
                        node.getNodeIdentifier(), node.getAssertRule());
            }
        }

        // 4. 仓储保存
        businessLinkRepository.save(businessLink);
        log.info("业务链路已创建：id={}，linkNo={}", businessLink.getId(), businessLink.getLinkNo());
        return businessLink.getId();
    }
}