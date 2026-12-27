package com.dwl.service.knowledge.infrastructure.ai;

import com.dwl.ai.client.AiServiceClient;
import com.dwl.ai.client.dto.knowledge.KnowledgeSearchCandidate;
import com.dwl.ai.client.dto.knowledge.KnowledgeSearchHit;
import com.dwl.ai.client.dto.knowledge.KnowledgeSearchRequest;
import com.dwl.ai.client.dto.knowledge.KnowledgeSearchResult;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.knowledge.dto.KnowledgeCandidateRow;
import com.dwl.dao.knowledge.dto.KnowledgeChunkSnippetRow;
import com.dwl.dao.knowledge.mapper.KnowledgeChunkMapper;
import com.dwl.model.domain.knowledge.port.KnowledgeSearchPort;
import com.dwl.model.domain.knowledge.port.KnowledgeSnippet;
import com.dwl.service.knowledge.config.KnowledgeProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 知识检索端口实现
 * <p>
 * 从存储读候选并下发，由 AI 服务做查询向量化与精确余弦，回表补正文并按命中顺序返回
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        知识检索端口实现
        
        从存储读候选并下发，由 AI 服务做查询向量化与精确余弦，回表补正文并按命中顺序返回
        """)
public class KnowledgeSearchAdapter implements KnowledgeSearchPort {

    /** 协作依赖：{@link KnowledgeChunkMapper} */
    private final KnowledgeChunkMapper knowledgeChunkMapper;

    /** 协作依赖：{@link AiServiceClient} */
    private final AiServiceClient aiServiceClient;

    /** 协作依赖：{@link KnowledgeProperties} */
    private final KnowledgeProperties knowledgeProperties;

    /**
     * 在指定知识库内检索
     *
     * @param knowledgeBaseId 知识库 ID，为空表示全部启用知识库
     * @param query           查询文本
     * @param topK            返回条数上限，小于等于 0 时使用配置默认值
     * @return 命中切片列表，按相似度降序
     */
    @Override
    public List<KnowledgeSnippet> search(Long knowledgeBaseId, String query, int topK) {
        if (!knowledgeProperties.isEnabled() || !StringUtils.isNotNull(query)) {
            return List.of();
        }

        String embeddingModel = knowledgeProperties.getEmbeddingModel();
        List<KnowledgeCandidateRow> rows = knowledgeChunkMapper.selectCandidates(
                knowledgeBaseId, embeddingModel, Math.max(knowledgeProperties.getMaxCandidates(), 1));
        List<KnowledgeCandidateRow> selected = selectSingleDimension(rows);
        if (selected.isEmpty()) {
            return List.of();
        }

        KnowledgeSearchRequest request = new KnowledgeSearchRequest();
        request.setQuery(query);
        request.setTopK(topK > 0 ? topK : knowledgeProperties.getTopK());
        request.setThreshold(knowledgeProperties.getThreshold());
        request.setEmbeddingModel(Objects.isNull(embeddingModel) ? "" : embeddingModel);
        request.setCandidates(selected.stream().map(this::toCandidate).toList());

        KnowledgeSearchResult result = aiServiceClient.searchKnowledge(request);
        if (Objects.isNull(result) || Objects.isNull(result.getHits()) || result.getHits().isEmpty()) {
            return List.of();
        }
        return toSnippets(result.getHits());
    }

    /**
     * 只保留同一维度的一组候选
     * <p>
     * 维度不一致的候选会让 AI 服务整批拒绝，因此这里按数量最多的维度取一组
     *
     * @param rows 候选行
     * @return 同一维度的候选
     */
    private List<KnowledgeCandidateRow> selectSingleDimension(List<KnowledgeCandidateRow> rows) {
        Map<Integer, List<KnowledgeCandidateRow>> byDim = rows.stream()
                .filter(row -> Objects.nonNull(row.getDim()) && row.getDim() > 0 && Objects.nonNull(row.getEmbedding()))
                .collect(Collectors.groupingBy(KnowledgeCandidateRow::getDim, LinkedHashMap::new, Collectors.toList()));
        if (byDim.isEmpty()) {
            return List.of();
        }
        List<KnowledgeCandidateRow> selected = byDim.values().stream()
                .max((left, right) -> Integer.compare(left.size(), right.size()))
                .orElse(List.of());
        if (byDim.size() > 1) {
            log.warn("知识候选结果混合了多个维度 {}，使用 dim={} 的 {} 条记录",
                    byDim.keySet(), selected.get(0).getDim(), selected.size());
        }
        return selected;
    }

    /**
     * 候选行转请求项
     *
     * @param row 候选行
     * @return 检索候选
     */
    private KnowledgeSearchCandidate toCandidate(KnowledgeCandidateRow row) {
        KnowledgeSearchCandidate candidate = new KnowledgeSearchCandidate();
        candidate.setChunkId(row.getChunkId());
        candidate.setDim(row.getDim());
        candidate.setEmbedding(Base64.getEncoder().encodeToString(row.getEmbedding()));
        return candidate;
    }

    /**
     * 命中回表组装片段
     *
     * @param hits AI 命中列表
     * @return 命中片段
     */
    private List<KnowledgeSnippet> toSnippets(List<KnowledgeSearchHit> hits) {
        List<Long> chunkIds = hits.stream()
                .map(KnowledgeSearchHit::getChunkId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (chunkIds.isEmpty()) {
            return List.of();
        }
        Map<Long, KnowledgeChunkSnippetRow> rows = knowledgeChunkMapper.selectSnippetsByIds(chunkIds).stream()
                .collect(Collectors.toMap(KnowledgeChunkSnippetRow::getChunkId, Function.identity(),
                        (left, right) -> left));

        List<KnowledgeSnippet> snippets = new ArrayList<>(hits.size());
        for (KnowledgeSearchHit hit : hits) {
            KnowledgeChunkSnippetRow row = rows.get(hit.getChunkId());
            if (Objects.isNull(row)) {
                log.warn("知识命中的文档分块已不存在：chunkId={}", hit.getChunkId());
                continue;
            }
            snippets.add(new KnowledgeSnippet(row.getChunkId(), row.getDocId(), row.getDocumentTitle(),
                    row.getContent(), Objects.isNull(hit.getScore()) ? 0.0 : hit.getScore()));
        }
        return snippets;
    }
}
