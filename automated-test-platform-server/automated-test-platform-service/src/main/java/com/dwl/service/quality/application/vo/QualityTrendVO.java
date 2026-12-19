package com.dwl.service.quality.application.vo;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.quality.aggregate.QualityDailyStats;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 质量趋势视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = QualityDailyStats.class, includeSuperclass = false)
@Schema(description = "质量趋势视图对象")
public class QualityTrendVO extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;
}
