package com.dwl.service.test_management.application.handler.tag;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.aggregate.CaseTag;
import com.dwl.model.domain.test_management.repository.CaseTagRepository;
import com.dwl.service.test_management.application.command.tag.CaseTagUpdateCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 更新用例标签命令处理器
 * <p>
 * 流程：加载聚合根 -> 聚合根内重命名 -> 仓储保存
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        更新用例标签命令处理器
        
        流程：加载聚合根 -> 聚合根内重命名 -> 仓储保存
        """)
public class UpdateCaseTagCommandHandler {

    private final CaseTagRepository caseTagRepository;

    /**
     * 处理更新用例标签命令
     *
     * @param id      标签 ID
     * @param command 更新用例标签命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(Long id, CaseTagUpdateCommand command) {
        CaseTag caseTag = caseTagRepository.findById(id);
        if (Objects.isNull(caseTag)) {
            throw new BusinessException(ErrorCode.TAG_NOT_FOUND);
        }
        caseTag.rename(command.getTagName(), command.getTagColor());
        caseTagRepository.save(caseTag);
        log.info("用例标签已更新：id={}，tagName={}", caseTag.getId(), caseTag.getTagName());
    }
}
