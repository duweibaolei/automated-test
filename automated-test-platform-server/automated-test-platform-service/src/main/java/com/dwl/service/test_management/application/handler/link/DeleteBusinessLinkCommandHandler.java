package com.dwl.service.test_management.application.handler.link;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import com.dwl.model.domain.test_management.repository.BusinessLinkRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 删除业务链路命令处理器
 * <p>
 * 逻辑删除：先校验链路存在，再交由仓储逻辑删除链路及其节点
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        删除业务链路命令处理器
        
        逻辑删除：先校验链路存在，再交由仓储逻辑删除链路及其节点
        """)
public class DeleteBusinessLinkCommandHandler {

    private final BusinessLinkRepository businessLinkRepository;

    /**
     * 处理删除业务链路命令
     *
     * @param id 链路 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(Long id) {
        BusinessLink businessLink = businessLinkRepository.findById(id);
        if (Objects.isNull(businessLink)) {
            throw new BusinessException(ErrorCode.BUSINESS_LINK_NOT_FOUND);
        }
        businessLinkRepository.deleteById(businessLink.getId());
        log.info("业务链路已逻辑删除：id={}，linkNo={}",
                businessLink.getId(), businessLink.getLinkNo());
    }
}
