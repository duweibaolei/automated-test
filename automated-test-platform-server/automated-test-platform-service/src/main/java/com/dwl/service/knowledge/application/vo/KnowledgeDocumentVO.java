package com.dwl.service.knowledge.application.vo;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.vo.BaseVO;
import com.dwl.model.domain.knowledge.aggregate.KnowledgeDocument;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 知识文档视图
 *
 * @Author ByDWL
 */
@Data
@Builder
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = KnowledgeDocument.class, includeSuperclass = false,
        exclude = "contentChecksum")
@Schema(description = "知识文档视图")
public class KnowledgeDocumentVO extends BaseVO {
    @Serial
    private static final long serialVersionUID = 1L;
}
