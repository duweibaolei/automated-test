package com.dwl.service.agent.infrastructure.ai;

import com.dwl.ai.client.AiServiceClient;
import com.dwl.ai.client.dto.memory.MemoryEmbedRequest;
import com.dwl.ai.client.dto.memory.MemoryEmbedResult;
import com.dwl.common.util.StringUtils;
import com.dwl.service.agent.config.AgentMemoryProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static com.dwl.common.constant.agent.AgentConstant.MEMORY_MAX_TEXT_LENGTH;
import static com.dwl.common.util.digest.DigestUtils.sha256Hex;
import static com.dwl.common.util.text.TextUtils.truncate;

/**
 * Agent 记忆向量化适配器
 * <p>
 * 调用 AI 服务的记忆向量化接口，把 base64 向量解码为小端 float32 原始字节并计算文本摘要；
 * 向量化失败只返回空值，由调用方决定是否降级，不阻断记忆落库
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        Agent 记忆向量化适配器
        
        调用 AI 服务的记忆向量化接口，把 base64 向量解码为小端 float32 原始字节并计算文本摘要；向量化失败只返回空值，由调用方决定是否降级，不阻断记忆落库
        """)
public class AgentMemoryEmbeddingAdapter {

    /** 协作依赖：{@link AiServiceClient} */
    private final AiServiceClient aiServiceClient;

    /** 协作依赖：{@link AgentMemoryProperties} */
    private final AgentMemoryProperties agentMemoryProperties;

    /**
     * 向量化单条记忆文本
     *
     * @param text 记忆文本
     * @return 向量化结果，关闭、空文本或返回异常时为空
     */
    public Optional<MemoryEmbedding> embed(String text) {
        if (!agentMemoryProperties.isEnabled() || !StringUtils.isNotNull(text)) {
            return Optional.empty();
        }
        String normalized = truncate(text, MEMORY_MAX_TEXT_LENGTH);
        MemoryEmbedRequest request = new MemoryEmbedRequest();
        request.setTexts(List.of(normalized));
        MemoryEmbedResult result = aiServiceClient.embedMemories(request);
        if (Objects.isNull(result) || Objects.isNull(result.getDim()) || result.getDim() <= 0
                || Objects.isNull(result.getVectors()) || result.getVectors().isEmpty()) {
            log.warn("记忆向量化未返回可用向量：textLength={}", normalized.length());
            return Optional.empty();
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(result.getVectors().get(0));
        } catch (IllegalArgumentException exception) {
            log.warn("记忆向量化返回的向量无法解码：{}", exception.getMessage());
            return Optional.empty();
        }
        if (bytes.length != result.getDim() * Float.BYTES) {
            log.warn("记忆向量字节长度与 dim 不匹配：dim={}，bytes={}",
                    result.getDim(), bytes.length);
            return Optional.empty();
        }
        return Optional.of(new MemoryEmbedding(result.getEmbeddingModel(), result.getDim(), bytes,
                sha256Hex(normalized)));
    }

    /**
     * 记忆向量化结果
     *
     * @param embeddingModel  向量模型
     * @param dim             向量维度
     * @param embedding       小端 float32 原始字节
     * @param contentChecksum 记忆文本 SHA-256
     */
    public record MemoryEmbedding(String embeddingModel, int dim, byte[] embedding,
                                  String contentChecksum) {
    }
}
