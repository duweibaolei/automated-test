package com.dwl.service.agent.infrastructure.ai;

import com.dwl.ai.client.AiServiceClient;
import com.dwl.ai.client.dto.memory.MemorySearchCandidate;
import com.dwl.ai.client.dto.memory.MemorySearchHit;
import com.dwl.ai.client.dto.memory.MemorySearchRequest;
import com.dwl.ai.client.dto.memory.MemorySearchResult;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.agent.aggregate.AgentMemory;
import com.dwl.model.domain.agent.port.AgentMemoryRecallPort;
import com.dwl.model.domain.agent.port.AgentMemorySnippet;
import com.dwl.model.domain.agent.repository.AgentMemoryRepository;
import com.dwl.service.agent.config.AgentMemoryProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.dwl.common.util.text.TextUtils.nullToEmpty;

/**
 * Agent 记忆语义召回端口实现
 * <p>
 * 从 agent_memory 读候选并下发，由 AI 服务做查询向量化与精确余弦，再按命中顺序组装片段；
 * AI 服务异常向上抛出，由调用方决定降级
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        Agent 记忆语义召回端口实现
        
        从 agent_memory 读候选并下发，由 AI 服务做查询向量化与精确余弦，再按命中顺序组装片段；AI 服务异常向上抛出，由调用方决定降级
        """)
public class AgentMemoryRecallAdapter implements AgentMemoryRecallPort {

    /** 协作依赖：{@link AgentMemoryRepository} */
    private final AgentMemoryRepository agentMemoryRepository;

    /** 协作依赖：{@link AiServiceClient} */
    private final AiServiceClient aiServiceClient;

    /** 协作依赖：{@link AgentMemoryProperties} */
    private final AgentMemoryProperties agentMemoryProperties;

    /**
     * 语义召回记忆
     *
     * @param query 查询文本
     * @param topK  返回条数上限
     * @return 命中片段
     */
    @Override
    public List<AgentMemorySnippet> recall(String query, int topK) {
        if (!agentMemoryProperties.isEnabled() || !StringUtils.isNotNull(query)) {
            return List.of();
        }
        List<AgentMemory> candidates = agentMemoryRepository.findRecallCandidates(
                agentMemoryProperties.getEmbeddingModel(),
                Math.max(agentMemoryProperties.getMaxCandidates(), 1));
        List<AgentMemory> selected = selectSingleDimension(candidates);
        if (selected.isEmpty()) {
            return List.of();
        }

        MemorySearchRequest request = new MemorySearchRequest();
        request.setQuery(query);
        request.setTopK(topK > 0 ? topK : agentMemoryProperties.getTopK());
        request.setThreshold(agentMemoryProperties.getThreshold());
        request.setEmbeddingModel(nullToEmpty(agentMemoryProperties.getEmbeddingModel()));
        request.setCandidates(selected.stream().map(this::toCandidate).toList());

        MemorySearchResult result = aiServiceClient.searchMemories(request);
        if (Objects.isNull(result) || Objects.isNull(result.getHits()) || result.getHits().isEmpty()) {
            return List.of();
        }
        return toSnippets(result.getHits(), selected);
    }

    /**
     * 只保留同一维度的一组候选
     * <p>
     * 维度不一致的候选会让 AI 服务整批拒绝，因此按数量最多的维度取一组
     *
     * @param memories 候选记忆
     * @return 同一维度的候选
     */
    private List<AgentMemory> selectSingleDimension(List<AgentMemory> memories) {
        Map<Integer, List<AgentMemory>> byDim = memories.stream()
                .filter(memory -> Objects.nonNull(memory.getDim()) && memory.getDim() > 0
                        && Objects.nonNull(memory.getEmbedding()))
                .collect(Collectors.groupingBy(AgentMemory::getDim, LinkedHashMap::new,
                        Collectors.toList()));
        if (byDim.isEmpty()) {
            return List.of();
        }
        List<AgentMemory> selected = byDim.values().stream()
                .max((left, right) -> Integer.compare(left.size(), right.size()))
                .orElse(List.of());
        if (byDim.size() > 1) {
            log.warn("记忆候选存在多种维度：{}，使用 dim={}，候选行数={}",
                    byDim.keySet(), selected.get(0).getDim(), selected.size());
        }
        return selected;
    }

    /**
     * 记忆转检索候选
     *
     * @param memory 记忆
     * @return 检索候选
     */
    private MemorySearchCandidate toCandidate(AgentMemory memory) {
        MemorySearchCandidate candidate = new MemorySearchCandidate();
        candidate.setMemoryId(memory.getId());
        candidate.setDim(memory.getDim());
        candidate.setEmbedding(Base64.getEncoder().encodeToString(memory.getEmbedding()));
        return candidate;
    }

    /**
     * 命中组装片段
     *
     * @param hits       AI 命中列表
     * @param candidates 候选记忆
     * @return 命中片段
     */
    private List<AgentMemorySnippet> toSnippets(List<MemorySearchHit> hits,
                                                List<AgentMemory> candidates) {
        Map<Long, AgentMemory> byId = candidates.stream()
                .filter(memory -> Objects.nonNull(memory.getId()))
                .collect(Collectors.toMap(AgentMemory::getId, Function.identity(),
                        (left, right) -> left));

        List<AgentMemorySnippet> snippets = new ArrayList<>(hits.size());
        for (MemorySearchHit hit : hits) {
            AgentMemory memory = byId.get(hit.getMemoryId());
            if (Objects.isNull(memory)) {
                log.warn("记忆命中对应的候选已不存在：memoryId={}", hit.getMemoryId());
                continue;
            }
            snippets.add(new AgentMemorySnippet(memory.getId(), memory.getMemoryType(),
                    memory.getSourceType(), memory.getPatternKey(), memory.getPatternValue(),
                    memory.getConfidence(), Objects.isNull(hit.getScore()) ? 0.0 : hit.getScore()));
        }
        return snippets;
    }
}
