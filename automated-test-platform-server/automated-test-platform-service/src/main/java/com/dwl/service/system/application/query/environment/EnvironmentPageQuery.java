package com.dwl.service.system.application.query.environment;

import com.dwl.common.query.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 环境分页查询
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Schema(description = "环境分页查询")
public class EnvironmentPageQuery extends PageQuery {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 环境编码 (模糊查询)
     */
    @Schema(description = "环境编码 (模糊查询)", example = "stag")
    private String envCode;

    /**
     * 环境名称 (模糊查询)
     */
    @Schema(description = "环境名称 (模糊查询)", example = "预发布")
    private String envName;

    /**
     * 状态筛选：1-启用 0-禁用 null-全部
     */
    @Schema(description = "状态筛选：1-启用 0-禁用 null-全部", example = "1")
    private Integer status;
}
