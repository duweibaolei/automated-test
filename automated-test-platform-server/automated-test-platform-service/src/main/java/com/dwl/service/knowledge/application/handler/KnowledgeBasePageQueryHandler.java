package com.dwl.service.knowledge.application.handler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.page.PageQueryExecutor;
import com.dwl.common.result.PageResult;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.knowledge.mapper.KnowledgeBaseMapper;
import com.dwl.model.domain.knowledge.aggregate.KnowledgeBase;
import com.dwl.service.knowledge.application.query.KnowledgeBasePageQuery;
import com.dwl.service.knowledge.application.vo.KnowledgeBaseVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 知识库分页查询处理器
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = "知识库分页查询处理器")
public class KnowledgeBasePageQueryHandler {

    private final KnowledgeBaseMapper knowledgeBaseMapper;

    /**
     * 分页查询知识库
     *
     * @param query 分页查询
     * @return 分页知识库
     */
    public PageResult<KnowledgeBaseVO> handle(KnowledgeBasePageQuery query) {
        LambdaQueryWrapper<KnowledgeBase> wrapper = new LambdaQueryWrapper<KnowledgeBase>()
                .like(StringUtils.isNotNull(query.getBaseCode()), KnowledgeBase::getBaseCode, query.getBaseCode())
                .like(StringUtils.isNotNull(query.getBaseName()), KnowledgeBase::getBaseName, query.getBaseName())
                .eq(Objects.nonNull(query.getStatus()), KnowledgeBase::getStatus, query.getStatus())
                .orderByDesc(KnowledgeBase::getCreatedAt);

        return PageQueryExecutor.execute(knowledgeBaseMapper, query, wrapper,
                record -> BeanCopyUtils.copy(record, KnowledgeBaseVO.class));
    }
}
