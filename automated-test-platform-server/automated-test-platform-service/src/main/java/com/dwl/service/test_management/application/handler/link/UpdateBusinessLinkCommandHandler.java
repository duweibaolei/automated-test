package com.dwl.service.test_management.application.handler.link;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import com.dwl.model.domain.test_management.repository.BusinessLinkRepository;
import com.dwl.service.test_management.application.command.link.BusinessLinkUpdateCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 更新业务链路命令处理器
 * <p>
 * 流程：加载聚合根 -> 更新基本信息 -> 可选状态变更 -> 仓储保存
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        更新业务链路命令处理器
        
        流程：加载聚合根 -> 更新基本信息 -> 可选状态变更 -> 仓储保存
        """)
public class UpdateBusinessLinkCommandHandler {

    private final BusinessLinkRepository businessLinkRepository;

    /**
     * 处理更新业务链路命令
     *
     * @param id      链路 ID
     * @param command 更新业务链路命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(Long id, BusinessLinkUpdateCommand command) {
        // 1. 加载聚合根
        BusinessLink businessLink = businessLinkRepository.findById(id);
        if (Objects.isNull(businessLink)) {
            throw new BusinessException(ErrorCode.BUSINESS_LINK_NOT_FOUND);
        }

        // 2. 聚合根内完成信息更新与状态变更
        businessLink.updateInfo(command.getLinkName(), command.getDescription(), command.getSource());
        businessLink.changeStatus(command.getStatus());

        // 3. 仓储保存
        businessLinkRepository.save(businessLink);
        log.info("业务链路已更新：id={}，status={}", businessLink.getId(), businessLink.getStatus());
    }
}
