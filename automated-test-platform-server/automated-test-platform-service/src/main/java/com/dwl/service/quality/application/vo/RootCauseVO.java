package com.dwl.service.quality.application.vo;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.quality.entity.AiRootCause;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * AI 根因分析视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = AiRootCause.class, includeSuperclass = false)
@Schema(description = "AI 根因分析视图对象")
public class RootCauseVO extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

}
