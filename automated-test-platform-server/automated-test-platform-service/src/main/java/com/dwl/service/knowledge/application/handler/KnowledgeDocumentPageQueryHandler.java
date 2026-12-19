package com.dwl.service.knowledge.application.handler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.page.PageQueryExecutor;
import com.dwl.common.result.PageResult;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.dao.knowledge.mapper.KnowledgeDocumentMapper;
import com.dwl.model.domain.knowledge.aggregate.KnowledgeDocument;
import com.dwl.service.knowledge.application.query.KnowledgeDocumentPageQuery;
import com.dwl.service.knowledge.application.vo.KnowledgeDocumentVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 知识文档分页查询处理器
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = "知识文档分页查询处理器")
public class KnowledgeDocumentPageQueryHandler {

    private final KnowledgeDocumentMapper knowledgeDocumentMapper;

    /**
     * 分页查询知识文档
     *
     * @param query 分页查询
     * @return 分页文档
     */
    public PageResult<KnowledgeDocumentVO> handle(KnowledgeDocumentPageQuery query) {
        LambdaQueryWrapper<KnowledgeDocument> wrapper = new LambdaQueryWrapper<KnowledgeDocument>()
                .eq(Objects.nonNull(query.getBaseId()), KnowledgeDocument::getBaseId, query.getBaseId())
                .eq(Objects.nonNull(query.getStatus()), KnowledgeDocument::getStatus, query.getStatus())
                .orderByDesc(KnowledgeDocument::getCreatedAt);

        return PageQueryExecutor.execute(knowledgeDocumentMapper, query, wrapper,
                record -> BeanCopyUtils.copy(record, KnowledgeDocumentVO.class));
    }
}
