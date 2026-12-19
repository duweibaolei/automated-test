package com.dwl.service.test_management.application.handler.tag;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.aggregate.CaseTag;
import com.dwl.model.domain.test_management.repository.CaseTagRepository;
import com.dwl.service.test_management.application.command.tag.CaseTagCreateCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 创建用例标签命令处理器
 * <p>
 * 流程：校验名称唯一 -> 聚合根工厂方法 -> 仓储保存
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        创建用例标签命令处理器
        
        流程：校验名称唯一 -> 聚合根工厂方法 -> 仓储保存
        """)
public class CreateCaseTagCommandHandler {

    private final CaseTagRepository caseTagRepository;

    /**
     * 处理创建用例标签命令
     *
     * @param command 创建用例标签命令
     * @return 新标签 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handle(CaseTagCreateCommand command) {
        // 1. 校验标签名称唯一
        if (caseTagRepository.existsByTagName(command.getTagName())) {
            throw new BusinessException(ErrorCode.TAG_NAME_EXISTS);
        }

        // 2. 工厂方法创建聚合根
        CaseTag caseTag = CaseTag.create(command.getTagName(), command.getTagColor());

        // 3. 仓储保存
        caseTagRepository.save(caseTag);
        log.info("用例标签已创建：id={}，tagName={}", caseTag.getId(), caseTag.getTagName());
        return caseTag.getId();
    }
}
