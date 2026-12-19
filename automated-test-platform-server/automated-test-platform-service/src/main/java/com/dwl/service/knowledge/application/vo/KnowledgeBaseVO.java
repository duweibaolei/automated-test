package com.dwl.service.knowledge.application.vo;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.vo.StatusVO;
import com.dwl.model.domain.knowledge.aggregate.KnowledgeBase;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 知识库视图
 *
 * @Author ByDWL
 */
@Data
@Builder
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = KnowledgeBase.class, includeSuperclass = false)
@Schema(description = "知识库视图")
public class KnowledgeBaseVO extends StatusVO {
    @Serial
    private static final long serialVersionUID = 1L;
}
