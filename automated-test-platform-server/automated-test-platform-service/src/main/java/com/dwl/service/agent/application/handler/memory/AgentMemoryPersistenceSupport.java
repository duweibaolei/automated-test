package com.dwl.service.agent.application.handler.memory;

import com.dwl.ai.client.dto.agent.AgentMemoryCandidate;
import com.dwl.common.enums.agent.AgentMemorySourceType;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.agent.aggregate.AgentMemory;
import com.dwl.model.domain.agent.repository.AgentMemoryRepository;
import com.dwl.service.agent.infrastructure.ai.AgentMemoryEmbeddingAdapter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static com.dwl.common.constant.agent.AgentConstant.ALLOWED_MEMORY_TYPES;
import static com.dwl.common.constant.agent.AgentConstant.RUN_MAX_PATTERN_VALUE_LENGTH;
import static com.dwl.common.util.text.TextUtils.trimAndTruncate;

/**
 * Agent 记忆持久化支撑
 * <p>
 * 负责记忆候选准入、按去重键落库或命中累加，以及事务提交后的向量补算；向量化失败只告警，
 * 记忆文本已在事务内落库，后续同键命中会再次尝试补算
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AgentMemoryPersistenceSupport {

    /** 协作依赖：{@link AgentMemoryRepository} */
    private final AgentMemoryRepository agentMemoryRepository;
    /** 协作依赖：{@link AgentMemoryEmbeddingAdapter} */
    private final AgentMemoryEmbeddingAdapter agentMemoryEmbeddingAdapter;

    /**
     * 按去重键落库记忆候选
     * <p>
     * 去重键为 (sourceType，patternKey)；命中已有记忆时递增命中次数并累加置信度，不覆盖原有模式值；
     * 只有类型、来源、键与值都通过准入规则的候选才会落库
     *
     * @param candidates 记忆候选
     * @return 落库条数与待向量化记忆
     */
    public MemoryPersistResult persistMemories(List<AgentMemoryCandidate> candidates) {
        if (Objects.isNull(candidates) || candidates.isEmpty()) {
            return new MemoryPersistResult(0, List.of());
        }
        int count = 0;
        List<AgentMemory> memoriesToEmbed = new ArrayList<>();
        for (AgentMemoryCandidate candidate : candidates) {
            AgentMemory memory = persistMemory(candidate);
            if (Objects.isNull(memory)) {
                continue;
            }
            count++;
            if (!memory.hasEmbedding()) {
                memoriesToEmbed.add(memory);
            }
        }
        return new MemoryPersistResult(count, memoriesToEmbed);
    }

    /**
     * 落库单条记忆候选
     *
     * @param candidate 记忆候选
     * @return 落库后的记忆，未通过准入时为 null
     */
    private AgentMemory persistMemory(AgentMemoryCandidate candidate) {
        if (!isPersistable(candidate)) {
            return null;
        }
        String sourceType = candidate.getSourceType().trim();
        String patternKey = candidate.getPatternKey().trim();
        String patternValue = trimAndTruncate(candidate.getPatternValue(), RUN_MAX_PATTERN_VALUE_LENGTH);
        Optional<AgentMemory> existing = agentMemoryRepository.findOne(sourceType, patternKey);
        if (existing.isPresent()) {
            AgentMemory memory = existing.get();
            memory.hit();
            agentMemoryRepository.save(memory);
            return memory;
        }
        AgentMemory memory = AgentMemory.create(candidate.getMemoryType(), sourceType, null,
                patternKey, patternValue, null);
        // 并发写入的唯一键冲突直接上抛：由调用方在事务之外整体重试，重试时走上面的命中累加分支
        agentMemoryRepository.save(memory);
        return memory;
    }

    /**
     * 事务提交后补算向量
     * <p>
     * 有事务时注册 afterCommit，无事务时（单测或非代理调用）立即执行；向量化失败只告警
     *
     * @param memories 待向量化记忆
     */
    public void embedAfterCommit(List<AgentMemory> memories) {
        if (memories.isEmpty()) {
            return;
        }
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            embedAndUpdate(memories);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            /**
             * 事务提交后执行记忆向量化
             */
            @Override
            public void afterCommit() {
                embedAndUpdate(memories);
            }
        });
    }

    /**
     * 向量化并回写向量字段
     *
     * @param memories 待向量化记忆
     */
    private void embedAndUpdate(List<AgentMemory> memories) {
        for (AgentMemory memory : memories) {
            try {
                embedQuietly(memory);
                if (memory.hasEmbedding()) {
                    agentMemoryRepository.updateEmbedding(memory);
                }
            } catch (RuntimeException exception) {
                log.warn("记忆向量回写失败：sourceType={}，patternKey={}，reason={}",
                        memory.getSourceType(), memory.getPatternKey(), exception.getMessage());
            }
        }
    }

    /**
     * 记忆准入判定
     * <p>
     * 只沉淀可复用的结论与偏好：记忆类型与来源类型必须在白名单内，模式键与模式值都不能为空
     *
     * @param candidate 记忆候选
     * @return 是否允许落库
     */
    private boolean isPersistable(AgentMemoryCandidate candidate) {
        if (Objects.isNull(candidate) || !StringUtils.isNotNull(candidate.getMemoryType())
                || !ALLOWED_MEMORY_TYPES.contains(candidate.getMemoryType().trim())) {
            return false;
        }
        if (!StringUtils.isNotNull(candidate.getSourceType())
                || !StringUtils.isNotNull(candidate.getPatternKey())
                || !StringUtils.isNotNull(candidate.getPatternValue())) {
            return false;
        }
        String sourceType = candidate.getSourceType().trim();
        return Arrays.stream(AgentMemorySourceType.values())
                .anyMatch(type -> type.getCode().equals(sourceType));
    }

    /**
     * 静默向量化
     * <p>
     * 向量化失败只告警，记忆仍然落库；后续同键命中时会再次尝试补算
     *
     * @param memory 记忆
     */
    private void embedQuietly(AgentMemory memory) {
        try {
            agentMemoryEmbeddingAdapter.embed(memory.memoryText())
                    .ifPresent(embedding -> memory.applyEmbedding(embedding.embeddingModel(),
                            embedding.dim(), embedding.embedding(), embedding.contentChecksum()));
        } catch (RuntimeException exception) {
            log.warn("记忆向量化失败，将不保存向量：sourceType={}，patternKey={}，reason={}",
                    memory.getSourceType(), memory.getPatternKey(), exception.getMessage());
        }
    }

    /**
     * 记忆落库结果
     *
     * @param persistedCount  落库条数
     * @param memoriesToEmbed 待向量化记忆
     */
    public record MemoryPersistResult(int persistedCount, List<AgentMemory> memoriesToEmbed) {
    }
}