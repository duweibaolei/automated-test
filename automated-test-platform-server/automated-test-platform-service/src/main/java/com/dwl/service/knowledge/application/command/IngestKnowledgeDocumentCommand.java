package com.dwl.service.knowledge.application.command;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 知识文档入库命令
 * <p>
 * Java 先算内容校验和做幂等短路，再调用 AI 切分与向量化，最后单事务写入文档与切片
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        知识文档入库命令
        
        Java 先算内容校验和做幂等短路，再调用 AI 切分与向量化，最后单事务写入文档与切片
        """)
public class IngestKnowledgeDocumentCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 知识库 ID
     */
    @NotNull(message = "知识库 ID 不能为空")
    @Schema(description = "知识库 ID",
            example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED)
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
    @Schema(description = "来源类型：manual/upload/url/case/defect/doc",
            example = "manual")
    private String sourceType;

    /**
     * 来源地址
     */
    @Schema(description = "来源地址",
            example = "https://example.com/doc")
    private String sourceUri;

    /**
     * 文档正文
     */
    @NotBlank(message = "文档正文不能为空")
    @Schema(description = "文档正文",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String content;
}
