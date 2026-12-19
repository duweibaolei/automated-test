package com.dwl.service.test_management.application.handler.testcase;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.service.test_management.application.command.testcase.tag.UnbindCaseTagsCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 解绑用例标签命令处理器
 * <p>
 * 流程：校验用例存在 -> 仓储按 tagId 解绑；tagId 为空时清空全部标签绑定
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        解绑用例标签命令处理器
        
        流程：校验用例存在 -> 仓储按 tagId 解绑；tagId 为空时清空全部标签绑定
        """)
public class UnbindCaseTagsCommandHandler {

    private final TestCaseRepository testCaseRepository;

    /**
     * 处理解绑用例标签命令
     *
     * @param command 解绑用例标签命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UnbindCaseTagsCommand command) {
        if (Objects.isNull(testCaseRepository.findById(command.getCaseId()))) {
            throw new BusinessException(ErrorCode.CASE_NOT_FOUND);
        }
        List<Long> tagIds = Objects.isNull(command.getTagId()) ? List.of() : List.of(command.getTagId());
        testCaseRepository.removeTagRelations(command.getCaseId(), tagIds);
        log.info("用例标签已解绑：caseId={}，tagId={}", command.getCaseId(), command.getTagId());
    }
}
