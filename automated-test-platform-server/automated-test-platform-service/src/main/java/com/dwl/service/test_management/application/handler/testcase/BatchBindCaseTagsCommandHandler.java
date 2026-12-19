package com.dwl.service.test_management.application.handler.testcase;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.repository.CaseTagRepository;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.service.test_management.application.command.testcase.tag.BatchBindCaseTagsCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.TAG_ID_REQUIRED_MESSAGE;

/**
 * 批量绑定用例标签命令处理器
 * <p>
 * 流程：用例与标签去重 -> 校验标签存在 -> 校验用例存在 -> 逐用例追加绑定 (幂等)；
 * 任一用例或标签不存在时整批回滚
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        批量绑定用例标签命令处理器
        
        流程：用例与标签去重 -> 校验标签存在 -> 校验用例存在 -> 逐用例追加绑定 (幂等)；任一用例或标签不存在时整批回滚
        """)
public class BatchBindCaseTagsCommandHandler {

    private final TestCaseRepository testCaseRepository;
    private final CaseTagRepository caseTagRepository;

    /**
     * 处理批量绑定用例标签命令
     *
     * @param command 批量绑定用例标签命令
     * @return 实际绑定用例数
     */
    @Transactional(rollbackFor = Exception.class)
    public int handle(BatchBindCaseTagsCommand command) {
        Set<Long> caseIds = new LinkedHashSet<>(command.getCaseIds());
        Set<Long> tagIds = new LinkedHashSet<>(command.getTagIds());

        // 1. 逐个校验标签存在
        for (Long tagId : tagIds) {
            if (Objects.isNull(tagId)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, TAG_ID_REQUIRED_MESSAGE);
            }
            if (Objects.isNull(caseTagRepository.findById(tagId))) {
                throw new BusinessException(ErrorCode.TAG_NOT_FOUND);
            }
        }

        // 2. 逐个校验用例存在
        for (Long caseId : caseIds) {
            if (Objects.isNull(caseId)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "用例 ID 不能为空");
            }
            if (Objects.isNull(testCaseRepository.findById(caseId))) {
                throw new BusinessException(ErrorCode.CASE_NOT_FOUND);
            }
        }

        // 3. 逐用例追加绑定，重复绑定幂等
        List<Long> tagIdList = tagIds.stream().toList();
        for (Long caseId : caseIds) {
            testCaseRepository.addTagRelations(caseId, tagIdList);
        }
        log.info("用例标签已批量绑定：caseCount={}，tagIds={}", caseIds.size(), tagIdList);
        return caseIds.size();
    }
}
