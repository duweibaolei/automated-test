package com.dwl.service.knowledge.application.service;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.knowledge.application.handler.query.KnowledgeBaseDetailQueryHandler;
import com.dwl.service.knowledge.application.handler.query.KnowledgeBasePageQueryHandler;
import com.dwl.service.knowledge.application.handler.query.KnowledgeDocumentPageQueryHandler;
import com.dwl.service.knowledge.application.handler.query.KnowledgeSearchQueryHandler;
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
 * 知识库查询应用服务
 * <p>
 * 编排知识库、知识文档分页详情与知识检索查询处理器，不承载领域规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        知识库查询应用服务
        
        编排知识库、知识文档分页详情与知识检索查询处理器，不承载领域规则
        """)
public class KnowledgeQueryService implements ApplicationService {

    /** 协作依赖：{@link KnowledgeBasePageQueryHandler} */
    private final KnowledgeBasePageQueryHandler knowledgeBasePageQueryHandler;
    /** 协作依赖：{@link KnowledgeBaseDetailQueryHandler} */
    private final KnowledgeBaseDetailQueryHandler knowledgeBaseDetailQueryHandler;
    /** 协作依赖：{@link KnowledgeDocumentPageQueryHandler} */
    private final KnowledgeDocumentPageQueryHandler knowledgeDocumentPageQueryHandler;
    /** 协作依赖：{@link KnowledgeSearchQueryHandler} */
    private final KnowledgeSearchQueryHandler knowledgeSearchQueryHandler;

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