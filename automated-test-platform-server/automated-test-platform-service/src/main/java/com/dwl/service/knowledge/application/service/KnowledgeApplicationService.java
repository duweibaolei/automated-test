package com.dwl.service.knowledge.application.service;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.knowledge.application.command.CreateKnowledgeBaseCommand;
import com.dwl.service.knowledge.application.command.DeleteKnowledgeBaseCommand;
import com.dwl.service.knowledge.application.command.IngestKnowledgeDocumentCommand;
import com.dwl.service.knowledge.application.command.UpdateKnowledgeBaseCommand;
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
 * 编排命令与查询处理器，不承载领域规则；写操作委托 {@link KnowledgeCommandService}，
 * 读操作委托 {@link KnowledgeQueryService}
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        知识库应用服务
        
        编排命令与查询处理器，不承载领域规则；写操作委托 KnowledgeCommandService，读操作委托 KnowledgeQueryService
        """)
public class KnowledgeApplicationService implements ApplicationService {

    /** 协作依赖：{@link KnowledgeCommandService} */
    private final KnowledgeCommandService knowledgeCommandService;
    /** 协作依赖：{@link KnowledgeQueryService} */
    private final KnowledgeQueryService knowledgeQueryService;

    /**
     * 创建知识库
     *
     * @param command 创建命令
     * @return 知识库 ID
     */
    public Long createKnowledgeBase(CreateKnowledgeBaseCommand command) {
        return knowledgeCommandService.createKnowledgeBase(command);
    }

    /**
     * 更新知识库
     *
     * @param command 更新命令
     */
    public void updateKnowledgeBase(UpdateKnowledgeBaseCommand command) {
        knowledgeCommandService.updateKnowledgeBase(command);
    }

    /**
     * 删除知识库
     *
     * @param command 删除命令
     */
    public void deleteKnowledgeBase(DeleteKnowledgeBaseCommand command) {
        knowledgeCommandService.deleteKnowledgeBase(command);
    }

    /**
     * 入库知识文档
     *
     * @param command 入库命令
     * @return 文档 ID
     */
    public Long ingestKnowledgeDocument(IngestKnowledgeDocumentCommand command) {
        return knowledgeCommandService.ingestKnowledgeDocument(command);
    }

    /**
     * 分页查询知识库
     *
     * @param query 分页查询
     * @return 分页知识库
     */
    public PageResult<KnowledgeBaseVO> pageKnowledgeBases(KnowledgeBasePageQuery query) {
        return knowledgeQueryService.pageKnowledgeBases(query);
    }

    /**
     * 查询知识库详情
     *
     * @param query 详情查询
     * @return 知识库 VO
     */
    public KnowledgeBaseVO getKnowledgeBase(KnowledgeBaseDetailQuery query) {
        return knowledgeQueryService.getKnowledgeBase(query);
    }

    /**
     * 分页查询知识文档
     *
     * @param query 分页查询
     * @return 分页文档
     */
    public PageResult<KnowledgeDocumentVO> pageKnowledgeDocuments(KnowledgeDocumentPageQuery query) {
        return knowledgeQueryService.pageKnowledgeDocuments(query);
    }

    /**
     * 执行知识检索
     *
     * @param query 检索查询
     * @return 检索视图
     */
    public KnowledgeSearchVO search(KnowledgeSearchQuery query) {
        return knowledgeQueryService.search(query);
    }
}