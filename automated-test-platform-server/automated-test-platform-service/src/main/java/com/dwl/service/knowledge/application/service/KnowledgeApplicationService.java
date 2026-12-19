package com.dwl.service.knowledge.application.service;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.knowledge.application.command.CreateKnowledgeBaseCommand;
import com.dwl.service.knowledge.application.command.DeleteKnowledgeBaseCommand;
import com.dwl.service.knowledge.application.command.IngestKnowledgeDocumentCommand;
import com.dwl.service.knowledge.application.command.UpdateKnowledgeBaseCommand;
import com.dwl.service.knowledge.application.handler.*;
import com.dwl.service.knowledge.application.query.KnowledgeBaseDetailQuery;
import com.dwl.service.knowledge.application.query.KnowledgeBasePageQuery;
import com.dwl.service.knowledge.application.query.KnowledgeDocumentPageQuery;
import com.dwl.service.knowledge.application.query.KnowledgeSearchQuery;
import com.dwl.service.knowledge.application.vo.KnowledgeBaseVO;
import com.dwl.service.knowledge.application.vo.KnowledgeDocumentVO;
import com.dwl.service.knowledge.application.vo.KnowledgeSearchVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 知识库应用服务
 * <p>
 * 编排命令与查询处理器，不承载领域规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        知识库应用服务
        
        编排命令与查询处理器，不承载领域规则
        """)
public class KnowledgeApplicationService implements ApplicationService {

    private final CreateKnowledgeBaseCommandHandler createKnowledgeBaseCommandHandler;

    private final UpdateKnowledgeBaseCommandHandler updateKnowledgeBaseCommandHandler;

    private final DeleteKnowledgeBaseCommandHandler deleteKnowledgeBaseCommandHandler;

    private final IngestKnowledgeDocumentCommandHandler ingestKnowledgeDocumentCommandHandler;

    private final KnowledgeBasePageQueryHandler knowledgeBasePageQueryHandler;

    private final KnowledgeBaseDetailQueryHandler knowledgeBaseDetailQueryHandler;

    private final KnowledgeDocumentPageQueryHandler knowledgeDocumentPageQueryHandler;

    private final KnowledgeSearchQueryHandler knowledgeSearchQueryHandler;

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

    /**
     * 分页查询知识库
     *
     * @param query 分页查询
     * @return 分页知识库
     */
    public PageResult<KnowledgeBaseVO> pageKnowledgeBases(KnowledgeBasePageQuery query) {
        return knowledgeBasePageQueryHandler.handle(query);
    }

    /**
     * 查询知识库详情
     *
     * @param query 详情查询
     * @return 知识库 VO
     */
    public KnowledgeBaseVO getKnowledgeBase(KnowledgeBaseDetailQuery query) {
        return knowledgeBaseDetailQueryHandler.handle(query);
    }

    /**
     * 分页查询知识文档
     *
     * @param query 分页查询
     * @return 分页文档
     */
    public PageResult<KnowledgeDocumentVO> pageKnowledgeDocuments(KnowledgeDocumentPageQuery query) {
        return knowledgeDocumentPageQueryHandler.handle(query);
    }

    /**
     * 执行知识检索
     *
     * @param query 检索查询
     * @return 检索视图
     */
    public KnowledgeSearchVO search(KnowledgeSearchQuery query) {
        return knowledgeSearchQueryHandler.handle(query);
    }
}
