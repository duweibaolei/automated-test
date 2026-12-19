package com.dwl.service.knowledge.application.handler;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.knowledge.aggregate.KnowledgeBase;
import com.dwl.model.domain.knowledge.repository.KnowledgeBaseRepository;
import com.dwl.service.knowledge.application.command.CreateKnowledgeBaseCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 创建知识库命令处理器
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = "创建知识库命令处理器")
public class CreateKnowledgeBaseCommandHandler {

    private final KnowledgeBaseRepository knowledgeBaseRepository;

    /**
     * 创建知识库
     *
     * @param command 创建命令
     * @return 知识库 ID
     */
    public Long handle(CreateKnowledgeBaseCommand command) {
        if (knowledgeBaseRepository.existsByBaseCode(command.getBaseCode())) {
            throw new BusinessException(ErrorCode.KNOWLEDGE_BASE_CODE_EXISTS);
        }
        KnowledgeBase knowledgeBase = KnowledgeBase.create(
                command.getBaseCode(), command.getBaseName(), command.getDescription());
        knowledgeBaseRepository.save(knowledgeBase);
        log.info("知识库已创建：id={}，code={}", knowledgeBase.getId(), knowledgeBase.getBaseCode());
        return knowledgeBase.getId();
    }
}
