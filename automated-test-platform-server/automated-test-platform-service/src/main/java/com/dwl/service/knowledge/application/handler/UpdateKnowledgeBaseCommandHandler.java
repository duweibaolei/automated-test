package com.dwl.service.knowledge.application.handler;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.knowledge.aggregate.KnowledgeBase;
import com.dwl.model.domain.knowledge.repository.KnowledgeBaseRepository;
import com.dwl.service.knowledge.application.command.UpdateKnowledgeBaseCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 更新知识库命令处理器
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = "更新知识库命令处理器")
public class UpdateKnowledgeBaseCommandHandler {

    private final KnowledgeBaseRepository knowledgeBaseRepository;

    /**
     * 更新知识库
     *
     * @param command 更新命令
     */
    public void handle(UpdateKnowledgeBaseCommand command) {
        KnowledgeBase knowledgeBase = knowledgeBaseRepository.findById(command.getBaseId());
        if (Objects.isNull(knowledgeBase)) {
            throw new BusinessException(ErrorCode.KNOWLEDGE_BASE_NOT_FOUND);
        }
        if (StringUtils.isNotNull(command.getBaseName())) {
            knowledgeBase.update(command.getBaseName(), command.getDescription());
        }
        knowledgeBase.changeStatus(command.getStatus());
        knowledgeBaseRepository.save(knowledgeBase);
        log.info("知识库已更新：id={}", knowledgeBase.getId());
    }
}
