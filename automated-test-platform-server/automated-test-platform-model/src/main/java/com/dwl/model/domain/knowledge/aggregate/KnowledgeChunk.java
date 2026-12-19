package com.dwl.model.domain.knowledge.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 知识切片实体
 * <p>
 * 切片是文档聚合内的实体，由文档仓储在同一事务内写入；向量按小端 float32 存 BLOB
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("knowledge_chunk")
@Schema(description = """
        知识切片实体
        
        切片是文档聚合内的实体，由文档仓储在同一事务内写入；向量按小端 float32 存 BLOB
        """)
public class KnowledgeChunk extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 文档 ID
     */
    @Schema(description = "文档 ID",
            example = "1")
    private Long docId;

    /**
     * 知识库 ID (冗余，用于按库取候选)
     */
    @Schema(description = "知识库 ID",
            example = "1")
    private Long baseId;

    /**
     * 切片序号
     */
    @Schema(description = "切片序号",
            example = "0")
    private Integer chunkIndex;

    /**
     * 切片文本
     */
    @Schema(description = "切片文本")
    private String content;

    /**
     * 切片内容 SHA-256
     */
    @Schema(description = "切片内容校验和")
    private String contentChecksum;

    /**
     * 向量模型
     */
    @Schema(description = "向量模型",
            example = "text-embedding-3-small")
    private String embeddingModel;

    /**
     * 向量维度
     */
    @Schema(description = "向量维度",
            example = "768")
    private Integer dim;

    /**
     * 向量 (小端 float32)
     */
    @Schema(description = "向量")
    private byte[] embedding;


    /**
     * 工厂方法：创建切片
     *
     * @param docId           文档 ID
     * @param baseId          知识库 ID
     * @param chunkIndex      切片序号
     * @param content         切片文本
     * @param contentChecksum 切片校验和
     * @param embeddingModel  向量模型
     * @param dim             向量维度
     * @param embedding       向量字节
     * @return 切片实体
     */
    public static KnowledgeChunk create(Long docId, Long baseId, int chunkIndex, String content,
                                        String contentChecksum, String embeddingModel, int dim,
                                        byte[] embedding) {
        return KnowledgeChunk.builder()
                .docId(docId)
                .baseId(baseId)
                .chunkIndex(chunkIndex)
                .content(content)
                .contentChecksum(contentChecksum)
                .embeddingModel(embeddingModel)
                .dim(dim)
                .embedding(embedding)
                .build();
    }
}
