package com.dwl.service.knowledge.application.handler;

import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.knowledge.port.KnowledgeSearchPort;
import com.dwl.model.domain.knowledge.port.KnowledgeSnippet;
import com.dwl.service.knowledge.application.query.KnowledgeSearchQuery;
import com.dwl.service.knowledge.application.vo.KnowledgeSearchHitVO;
import com.dwl.service.knowledge.application.vo.KnowledgeSearchVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 知识检索查询处理器
 * <p>
 * 跨域检索统一走端口，本处理器只做 VO 组装
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        知识检索查询处理器
        
        跨域检索统一走端口，本处理器只做 VO 组装
        """)
public class KnowledgeSearchQueryHandler {

    private final KnowledgeSearchPort knowledgeSearchPort;

    /**
     * 执行知识检索
     *
     * @param query 检索查询
     * @return 检索视图
     */
    public KnowledgeSearchVO handle(KnowledgeSearchQuery query) {
        int topK = Objects.isNull(query.getTopK()) ? 0 : query.getTopK();
        List<KnowledgeSnippet> snippets = knowledgeSearchPort.search(query.getBaseId(), query.getQuery(), topK);
        List<KnowledgeSearchHitVO> hits = BeanCopyUtils.copyList(snippets, KnowledgeSearchHitVO.class);
        return KnowledgeSearchVO.builder()
                .query(query.getQuery())
                .hits(hits)
                .count(hits.size())
                .build();
    }
}
