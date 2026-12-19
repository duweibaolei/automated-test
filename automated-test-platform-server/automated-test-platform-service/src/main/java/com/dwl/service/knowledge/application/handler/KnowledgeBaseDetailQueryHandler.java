package com.dwl.service.knowledge.application.handler;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.knowledge.aggregate.KnowledgeBase;
import com.dwl.model.domain.knowledge.repository.KnowledgeBaseRepository;
import com.dwl.service.knowledge.application.query.KnowledgeBaseDetailQuery;
import com.dwl.service.knowledge.application.vo.KnowledgeBaseVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 知识库详情查询处理器
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = "知识库详情查询处理器")
public class KnowledgeBaseDetailQueryHandler {

    private final KnowledgeBaseRepository knowledgeBaseRepository;

    /**
     * 查询知识库详情
     *
     * @param query 详情查询
     * @return 知识库 VO
     */
    public KnowledgeBaseVO handle(KnowledgeBaseDetailQuery query) {
        KnowledgeBase knowledgeBase = knowledgeBaseRepository.findById(query.getBaseId());
        if (Objects.isNull(knowledgeBase)) {
            throw new BusinessException(ErrorCode.KNOWLEDGE_BASE_NOT_FOUND);
        }
        return BeanCopyUtils.copy(knowledgeBase, KnowledgeBaseVO.class);
    }
}
