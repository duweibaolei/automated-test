package com.dwl.service.test_management.application.handler.testcase;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.repository.BusinessLinkRepository;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.service.test_management.application.command.testcase.link.BindCaseLinksCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * 绑定用例链路命令处理器
 * <p>
 * 流程：校验用例存在 -> 校验每条链路存在 -> 仓储追加绑定 (幂等)
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        绑定用例链路命令处理器
        
        流程：校验用例存在 -> 校验每条链路存在 -> 仓储追加绑定 (幂等)
        """)
public class BindCaseLinksCommandHandler {

    private final TestCaseRepository testCaseRepository;
    private final BusinessLinkRepository businessLinkRepository;

    /**
     * 处理绑定用例链路命令
     *
     * @param command 绑定用例链路命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(BindCaseLinksCommand command) {
        // 1. 用例必须存在
        if (Objects.isNull(testCaseRepository.findById(command.getCaseId()))) {
            throw new BusinessException(ErrorCode.CASE_NOT_FOUND);
        }

        // 2. 逐条校验链路存在，同一批次内去重
        Set<Long> linkIds = new LinkedHashSet<>(command.getLinkIds());
        for (Long linkId : linkIds) {
            if (Objects.isNull(linkId)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "链路 ID 不能为空");
            }
            if (Objects.isNull(businessLinkRepository.findById(linkId))) {
                throw new BusinessException(ErrorCode.BUSINESS_LINK_NOT_FOUND);
            }
        }

        // 3. 仓储追加绑定，重复绑定幂等
        testCaseRepository.addLinkRelations(command.getCaseId(), linkIds.stream().toList());
        log.info("用例业务链路已绑定：caseId={}，linkIds={}", command.getCaseId(), linkIds);
    }
}
