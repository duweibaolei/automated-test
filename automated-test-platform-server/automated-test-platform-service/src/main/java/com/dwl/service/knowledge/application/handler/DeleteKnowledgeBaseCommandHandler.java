package com.dwl.service.knowledge.application.handler;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.knowledge.aggregate.KnowledgeBase;
import com.dwl.model.domain.knowledge.repository.KnowledgeBaseRepository;
import com.dwl.service.knowledge.application.command.DeleteKnowledgeBaseCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 删除知识库命令处理器
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = "删除知识库命令处理器")
public class DeleteKnowledgeBaseCommandHandler {

    private final KnowledgeBaseRepository knowledgeBaseRepository;

    /**
     * 逻辑删除知识库
     *
     * @param command 删除命令
     */
    public void handle(DeleteKnowledgeBaseCommand command) {
        KnowledgeBase knowledgeBase = knowledgeBaseRepository.findById(command.getBaseId());
        if (Objects.isNull(knowledgeBase)) {
            throw new BusinessException(ErrorCode.KNOWLEDGE_BASE_NOT_FOUND);
        }
        knowledgeBase.delete();
        knowledgeBaseRepository.save(knowledgeBase);
        log.info("知识库已删除：id={}", knowledgeBase.getId());
    }
}
