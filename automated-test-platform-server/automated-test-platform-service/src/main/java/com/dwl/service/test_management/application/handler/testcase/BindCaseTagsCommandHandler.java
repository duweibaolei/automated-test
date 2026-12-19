package com.dwl.service.test_management.application.handler.testcase;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.repository.CaseTagRepository;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.service.test_management.application.command.testcase.tag.BindCaseTagsCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.TAG_ID_REQUIRED_MESSAGE;

/**
 * 绑定用例标签命令处理器
 * <p>
 * 流程：校验用例存在 -> 校验每个标签存在 -> 仓储追加绑定 (幂等)
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        绑定用例标签命令处理器
        
        流程：校验用例存在 -> 校验每个标签存在 -> 仓储追加绑定 (幂等)
        """)
public class BindCaseTagsCommandHandler {

    private final TestCaseRepository testCaseRepository;
    private final CaseTagRepository caseTagRepository;

    /**
     * 处理绑定用例标签命令
     *
     * @param command 绑定用例标签命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(BindCaseTagsCommand command) {
        // 1. 用例必须存在
        if (Objects.isNull(testCaseRepository.findById(command.getCaseId()))) {
            throw new BusinessException(ErrorCode.CASE_NOT_FOUND);
        }

        // 2. 逐个校验标签存在，同一批次内去重
        Set<Long> tagIds = new LinkedHashSet<>(command.getTagIds());
        for (Long tagId : tagIds) {
            if (Objects.isNull(tagId)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, TAG_ID_REQUIRED_MESSAGE);
            }
            if (Objects.isNull(caseTagRepository.findById(tagId))) {
                throw new BusinessException(ErrorCode.TAG_NOT_FOUND);
            }
        }

        // 3. 仓储追加绑定，重复绑定幂等
        testCaseRepository.addTagRelations(command.getCaseId(), tagIds.stream().toList());
        log.info("用例标签已绑定：caseId={}，tagIds={}", command.getCaseId(), tagIds);
    }
}
