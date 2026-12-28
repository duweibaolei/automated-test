package com.dwl.service.ai;

import com.dwl.ai.client.dto.knowledge.KnowledgeContextItem;
import com.dwl.ai.client.dto.memory.MemoryContextItem;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.agent.port.AgentMemoryRecallPort;
import com.dwl.model.domain.agent.port.AgentMemorySnippet;
import com.dwl.model.domain.knowledge.port.KnowledgeSearchPort;
import com.dwl.model.domain.knowledge.port.KnowledgeSnippet;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * AI 上下文装配器
 * <p>
 * 统一完成知识检索与 Agent 记忆召回，并在检索异常时降级为空上下文，
 * 供变更摘要、风险评估与用例生成等 AI 适配器复用。
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiContextAssembler {

    /** 协作依赖：{@link KnowledgeSearchPort} */
    private final KnowledgeSearchPort knowledgeSearchPort;
    /** 协作依赖：{@link AgentMemoryRecallPort} */
    private final AgentMemoryRecallPort agentMemoryRecallPort;

    /**
     * 按查询文本装配知识上下文与记忆上下文
     *
     * @param query 查询文本
     * @param scene 场景名称，用于失败日志定位
     * @return AI 上下文
     */
    public AiContext assemble(String query, String scene) {
        return new AiContext(searchKnowledgeContext(query, scene), searchMemoryContext(query, scene));
    }

    /**
     * 检索知识上下文，失败时降级为空列表
     *
     * @param query 查询文本
     * @param scene 场景名称
     * @return 知识上下文
     */
    private List<KnowledgeContextItem> searchKnowledgeContext(String query, String scene) {
        if (!StringUtils.isNotNull(query)) {
            return List.of();
        }
        try {
            return knowledgeSearchPort.search(null, query, 0).stream()
                    .filter(Objects::nonNull)
                    .map(this::toContextItem)
                    .toList();
        } catch (RuntimeException exception) {
            log.warn("{}的知识检索失败，将在无上下文情况下继续：{}", scene, exception.getMessage());
            return List.of();
        }
    }

    /**
     * 命中片段转知识上下文
     *
     * @param snippet 命中片段
     * @return 知识上下文项
     */
    private KnowledgeContextItem toContextItem(KnowledgeSnippet snippet) {
        return BeanCopyUtils.copy(snippet, KnowledgeContextItem.class);
    }

    /**
     * 召回记忆上下文，失败时降级为空列表
     *
     * @param query 查询文本
     * @param scene 场景名称
     * @return 记忆上下文
     */
    private List<MemoryContextItem> searchMemoryContext(String query, String scene) {
        if (!StringUtils.isNotNull(query)) {
            return List.of();
        }
        try {
            return agentMemoryRecallPort.recall(query, 0).stream()
                    .filter(Objects::nonNull)
                    .map(this::toMemoryContextItem)
                    .toList();
        } catch (RuntimeException exception) {
            log.warn("{}的记忆召回失败，将在无记忆上下文情况下继续：{}", scene, exception.getMessage());
            return List.of();
        }
    }

    /**
     * 记忆片段转记忆上下文
     *
     * @param snippet 记忆片段
     * @return 记忆上下文项
     */
    private MemoryContextItem toMemoryContextItem(AgentMemorySnippet snippet) {
        return BeanCopyUtils.copy(snippet, MemoryContextItem.class);
    }

    /**
     * AI 上下文结果
     *
     * @param knowledgeContext 知识上下文
     * @param memoryContext    记忆上下文
     * @Author ByDWL
     */
    public record AiContext(List<KnowledgeContextItem> knowledgeContext,
                            List<MemoryContextItem> memoryContext) {
    }
}