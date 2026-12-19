package com.dwl.service.knowledge.application.handler;

import com.dwl.ai.client.AiServiceClient;
import com.dwl.ai.client.dto.knowledge.KnowledgeChunkResult;
import com.dwl.ai.client.dto.knowledge.KnowledgePrepareRequest;
import com.dwl.ai.client.dto.knowledge.KnowledgePrepareResult;
import com.dwl.common.enums.EnableStatus;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.knowledge.KnowledgeDocumentStatus;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.knowledge.aggregate.KnowledgeBase;
import com.dwl.model.domain.knowledge.aggregate.KnowledgeChunk;
import com.dwl.model.domain.knowledge.aggregate.KnowledgeDocument;
import com.dwl.model.domain.knowledge.repository.KnowledgeBaseRepository;
import com.dwl.model.domain.knowledge.repository.KnowledgeDocumentRepository;
import com.dwl.service.knowledge.application.command.IngestKnowledgeDocumentCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

import static com.dwl.common.util.digest.DigestUtils.sha256Hex;

/**
 * 知识文档入库命令处理器
 * <p>
 * 幂等键为 (知识库ID，内容校验和)；AI 只做切分与向量化，文档与切片在本地单事务写入
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        知识文档入库命令处理器
        
        幂等键为 (知识库ID，内容校验和)；AI 只做切分与向量化，文档与切片在本地单事务写入
        """)
public class IngestKnowledgeDocumentCommandHandler {

    private static final int FLOAT_SIZE = 4;

    private final KnowledgeBaseRepository knowledgeBaseRepository;

    private final KnowledgeDocumentRepository knowledgeDocumentRepository;

    private final AiServiceClient aiServiceClient;

    /**
     * 入库知识文档
     *
     * @param command 入库命令
     * @return 文档 ID
     */
    public Long handle(IngestKnowledgeDocumentCommand command) {
        KnowledgeBase knowledgeBase = knowledgeBaseRepository.findById(command.getBaseId());
        if (Objects.isNull(knowledgeBase)) {
            throw new BusinessException(ErrorCode.KNOWLEDGE_BASE_NOT_FOUND);
        }
        if (!EnableStatus.isEnabled(knowledgeBase.getStatus())) {
            throw new BusinessException(ErrorCode.KNOWLEDGE_BASE_DISABLED);
        }
        if (!StringUtils.isNotNull(command.getContent())) {
            throw new BusinessException(ErrorCode.KNOWLEDGE_DOCUMENT_CONTENT_EMPTY);
        }

        String checksum = sha256Hex(command.getContent());
        Optional<KnowledgeDocument> existing =
                knowledgeDocumentRepository.findByChecksum(command.getBaseId(), checksum);
        if (existing.isPresent() && KnowledgeDocumentStatus.READY.getValue()
                .equals(existing.get().getStatus())) {
            log.info("知识文档已存在，复用已有文档：docId={}", existing.get().getId());
            return existing.get().getId();
        }

        KnowledgePrepareResult prepared = aiServiceClient.prepareKnowledge(buildRequest(command, existing));
        validate(prepared, checksum);
        int dim = prepared.getDim();
        String embeddingModel = prepared.getEmbeddingModel();

        KnowledgeDocument document = existing.orElseGet(() -> KnowledgeDocument.ready(
                command.getBaseId(),
                resolveTitle(command.getTitle()),
                resolveSourceType(command.getSourceType()),
                command.getSourceUri(),
                checksum,
                prepared.getCharCount(),
                prepared.getChunkCount(),
                embeddingModel,
                dim));
        if (existing.isPresent()) {
            document.markReady(resolveTitle(command.getTitle()), resolveSourceType(command.getSourceType()),
                    command.getSourceUri(), checksum, prepared.getCharCount(), prepared.getChunkCount(),
                    embeddingModel, dim);
        }

        List<KnowledgeChunk> chunks = new ArrayList<>(prepared.getChunks().size());
        for (KnowledgeChunkResult chunkResult : prepared.getChunks()) {
            chunks.add(KnowledgeChunk.create(document.getId(), command.getBaseId(), chunkResult.getChunkIndex(),
                    chunkResult.getContent(), chunkResult.getContentChecksum(), embeddingModel, dim,
                    decodeEmbedding(chunkResult.getEmbedding(), dim)));
        }
        knowledgeDocumentRepository.saveWithChunks(document, chunks);
        log.info("知识文档已入库：docId={}，chunks={}", document.getId(), chunks.size());
        return document.getId();
    }

    /**
     * 构建 AI 请求
     *
     * @param command  入库命令
     * @param existing 已存在的文档
     * @return AI 请求
     */
    private KnowledgePrepareRequest buildRequest(IngestKnowledgeDocumentCommand command,
                                                 Optional<KnowledgeDocument> existing) {
        return BeanCopyUtils.copy(command, KnowledgePrepareRequest.class, (source, target) -> {
            target.setKnowledgeBaseId(source.getBaseId());
            target.setDocumentId(existing.map(KnowledgeDocument::getId).orElse(0L));
            target.setTitle(resolveTitle(source.getTitle()));
            target.setSourceType(resolveSourceType(source.getSourceType()));
            target.setSourceUri(Objects.isNull(source.getSourceUri()) ? "" : source.getSourceUri());
        });
    }

    /**
     * 校验 AI 返回
     *
     * @param prepared 入库准备结果
     * @param checksum 本地内容校验和
     */
    private void validate(KnowledgePrepareResult prepared, String checksum) {
        if (Objects.isNull(prepared)
                || !StringUtils.isNotNull(prepared.getEmbeddingModel())
                || Objects.isNull(prepared.getDim())
                || prepared.getDim() <= 0
                || Objects.isNull(prepared.getChunks())
                || prepared.getChunks().isEmpty()
                || !checksum.equals(prepared.getDocumentChecksum())) {
            throw new BusinessException(ErrorCode.KNOWLEDGE_DOCUMENT_INGEST_FAILED,
                    "向量服务返回不完整或校验和不一致");
        }
    }

    /**
     * 解析向量
     *
     * @param embedding 向量 base64
     * @param dim       向量维度
     * @return 向量字节
     */
    private byte[] decodeEmbedding(String embedding, int dim) {
        if (!StringUtils.isNotNull(embedding)) {
            throw new BusinessException(ErrorCode.KNOWLEDGE_DOCUMENT_INGEST_FAILED,
                    "向量为空");
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(embedding);
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(ErrorCode.KNOWLEDGE_DOCUMENT_INGEST_FAILED,
                    "向量 base64 非法", exception);
        }
        if (bytes.length != dim * FLOAT_SIZE) {
            throw new BusinessException(ErrorCode.KNOWLEDGE_DOCUMENT_INGEST_FAILED,
                    "向量字节长度与维度不一致");
        }
        return bytes;
    }

    /**
     * 解析标题
     *
     * @param title 标题
     * @return 非空标题
     */
    private String resolveTitle(String title) {
        return StringUtils.isNotNull(title) ? title.trim() : "未命名文档";
    }

    /**
     * 解析来源类型
     *
     * @param sourceType 来源类型
     * @return 非空来源类型
     */
    private String resolveSourceType(String sourceType) {
        return StringUtils.isNotNull(sourceType) ? sourceType.trim() : SourceType.MANUAL.getCode();
    }
}
