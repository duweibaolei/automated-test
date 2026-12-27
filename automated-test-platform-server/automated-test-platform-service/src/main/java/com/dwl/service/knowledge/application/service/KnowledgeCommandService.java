package com.dwl.service.knowledge.application.service;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.knowledge.application.command.CreateKnowledgeBaseCommand;
import com.dwl.service.knowledge.application.command.DeleteKnowledgeBaseCommand;
import com.dwl.service.knowledge.application.command.IngestKnowledgeDocumentCommand;
import com.dwl.service.knowledge.application.command.UpdateKnowledgeBaseCommand;
import com.dwl.service.knowledge.application.handler.command.base.CreateKnowledgeBaseCommandHandler;
import com.dwl.service.knowledge.application.handler.command.base.DeleteKnowledgeBaseCommandHandler;
import com.dwl.service.knowledge.application.handler.command.document.IngestKnowledgeDocumentCommandHandler;
import com.dwl.service.knowledge.application.handler.command.base.UpdateKnowledgeBaseCommandHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 知识库写操作应用服务
 * <p>
 * 编排知识库创建、更新、删除与文档入库命令处理器，不承载领域规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        知识库写操作应用服务
        
        编排知识库创建、更新、删除与文档入库命令处理器，不承载领域规则
        """)
public class KnowledgeCommandService implements ApplicationService {

    /** 协作依赖：{@link CreateKnowledgeBaseCommandHandler} */
    private final CreateKnowledgeBaseCommandHandler createKnowledgeBaseCommandHandler;
    /** 协作依赖：{@link UpdateKnowledgeBaseCommandHandler} */
    private final UpdateKnowledgeBaseCommandHandler updateKnowledgeBaseCommandHandler;
    /** 协作依赖：{@link DeleteKnowledgeBaseCommandHandler} */
    private final DeleteKnowledgeBaseCommandHandler deleteKnowledgeBaseCommandHandler;
    /** 协作依赖：{@link IngestKnowledgeDocumentCommandHandler} */
    private final IngestKnowledgeDocumentCommandHandler ingestKnowledgeDocumentCommandHandler;

    /**
     * 创建知识库
     *
     * @param command 创建命令
     * @return 知识库 ID
     */
    public Long createKnowledgeBase(CreateKnowledgeBaseCommand command) {
        return createKnowledgeBaseCommandHandler.handle(command);
    }

    /**
     * 更新知识库
     *
     * @param command 更新命令
     */
    public void updateKnowledgeBase(UpdateKnowledgeBaseCommand command) {
        updateKnowledgeBaseCommandHandler.handle(command);
    }

    /**
     * 删除知识库
     *
     * @param command 删除命令
     */
    public void deleteKnowledgeBase(DeleteKnowledgeBaseCommand command) {
        deleteKnowledgeBaseCommandHandler.handle(command);
    }

    /**
     * 入库知识文档
     *
     * @param command 入库命令
     * @return 文档 ID
     */
    public Long ingestKnowledgeDocument(IngestKnowledgeDocumentCommand command) {
        return ingestKnowledgeDocumentCommandHandler.handle(command);
    }
}