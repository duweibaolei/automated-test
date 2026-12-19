package com.dwl.service.quality.application.query;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 质量趋势查询
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = "质量趋势查询")
public class QualityTrendQuery implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 查询最近天数，范围 1-90
     */
    @Schema(description = "查询最近天数，范围 1-90",
            example = "30")
    private int days;

    /**
     * 执行环境 ID 过滤，0 表示未指定环境，不传则返回全部维度
     */
    @Schema(description = "执行环境 ID 过滤，0 表示未指定环境，不传则返回全部维度",
            example = "1")
    private Long envId;

    /**
     * 浏览器类型过滤，不传则返回全部维度
     */
    @Schema(description = "浏览器类型过滤，不传则返回全部维度",
            example = "chromium")
    private String browserType;
}
