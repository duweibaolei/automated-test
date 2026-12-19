package com.dwl.service.test_management.application.handler.testcase;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.service.test_management.application.command.testcase.link.UnbindCaseLinksCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 解绑用例链路命令处理器
 * <p>
 * 流程：校验用例存在 -> 仓储按 linkId 解绑；linkId 为空时清空全部链路绑定
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        解绑用例链路命令处理器
        
        流程：校验用例存在 -> 仓储按 linkId 解绑；linkId 为空时清空全部链路绑定
        """)
public class UnbindCaseLinksCommandHandler {

    private final TestCaseRepository testCaseRepository;

    /**
     * 处理解绑用例链路命令
     *
     * @param command 解绑用例链路命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UnbindCaseLinksCommand command) {
        if (Objects.isNull(testCaseRepository.findById(command.getCaseId()))) {
            throw new BusinessException(ErrorCode.CASE_NOT_FOUND);
        }
        List<Long> linkIds = Objects.isNull(command.getLinkId()) ? List.of() : List.of(command.getLinkId());
        testCaseRepository.removeLinkRelations(command.getCaseId(), linkIds);
        log.info("用例业务链路已解绑：caseId={}，linkId={}", command.getCaseId(), command.getLinkId());
    }
}
