package com.dwl.model.domain.knowledge.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.AggregateRoot;
import com.dwl.common.enums.knowledge.KnowledgeDocumentStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 知识文档聚合根
 * <p>
 * 文档与切片在同一个本地事务内写入；入库幂等键为 (知识库ID，内容校验和)
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("knowledge_document")
@Schema(description = """
        知识文档聚合根
        
        文档与切片在同一个本地事务内写入；入库幂等键为 (知识库ID，内容校验和)
        """)
public class KnowledgeDocument extends AggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 所属知识库 ID
     */
    @Schema(description = "所属知识库 ID",
            example = "1")
    private Long baseId;

    /**
     * 文档标题
     */
    @Schema(description = "文档标题",
            example = "登录模块说明")
    private String title;

    /**
     * 来源类型：manual/upload/url/case/defect/doc
     */
    @Schema(description = "来源类型",
            example = "manual")
    private String sourceType;

    /**
     * 来源地址
     */
    @Schema(description = "来源地址",
            example = "https://example.com/doc")
    private String sourceUri;

    /**
     * 文档内容 SHA-256
     */
    @Schema(description = "文档内容校验和")
    private String contentChecksum;

    /**
     * 文档字符数
     */
    @Schema(description = "文档字符数",
            example = "1024")
    private Integer charCount;

    /**
     * 切片数量
     */
    @Schema(description = "切片数量",
            example = "2")
    private Integer chunkCount;

    /**
     * 状态：0-待处理 1-处理中 2-已就绪 3-失败
     */
    @Schema(description = "状态：0-待处理 1-处理中 2-已就绪 3-失败",
            example = "2")
    private Integer status;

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
     * 失败原因
     */
    @Schema(description = "失败原因")
    private String errorMessage;


    /**
     * 工厂方法：创建已就绪的文档
     *
     * @param baseId          知识库 ID
     * @param title           文档标题
     * @param sourceType      来源类型
     * @param sourceUri       来源地址
     * @param contentChecksum 内容校验和
     * @param charCount       字符数
     * @param chunkCount      切片数
     * @param embeddingModel  向量模型
     * @param dim             向量维度
     * @return 文档聚合根
     */
    public static KnowledgeDocument ready(Long baseId, String title, String sourceType, String sourceUri,
                                          String contentChecksum, int charCount, int chunkCount,
                                          String embeddingModel, int dim) {
        return KnowledgeDocument.builder()
                .baseId(baseId)
                .title(title)
                .sourceType(sourceType)
                .sourceUri(sourceUri)
                .contentChecksum(contentChecksum)
                .charCount(charCount)
                .chunkCount(chunkCount)
                .status(KnowledgeDocumentStatus.READY.getValue())
                .embeddingModel(embeddingModel)
                .dim(dim)
                .errorMessage("")
                .build();
    }

    /**
     * 标记为已就绪并刷新计算字段
     *
     * @param title           文档标题
     * @param sourceType      来源类型
     * @param sourceUri       来源地址
     * @param contentChecksum 内容校验和
     * @param charCount       字符数
     * @param chunkCount      切片数
     * @param embeddingModel  向量模型
     * @param dim             向量维度
     */
    public void markReady(String title, String sourceType, String sourceUri, String contentChecksum,
                          int charCount, int chunkCount, String embeddingModel, int dim) {
        this.title = title;
        this.sourceType = sourceType;
        this.sourceUri = sourceUri;
        this.contentChecksum = contentChecksum;
        this.charCount = charCount;
        this.chunkCount = chunkCount;
        this.embeddingModel = embeddingModel;
        this.dim = dim;
        this.status = KnowledgeDocumentStatus.READY.getValue();
        this.errorMessage = "";
    }

    /**
     * 标记为失败
     *
     * @param message 失败原因
     */
    public void markFailed(String message) {
        this.status = KnowledgeDocumentStatus.FAILED.getValue();
        this.errorMessage = message;
    }
}
