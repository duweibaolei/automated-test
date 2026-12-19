package com.dwl.service.system.application.query.envvariable;

import com.dwl.common.query.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 环境变量分页查询
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Schema(description = "环境变量分页查询")
public class EnvVariablePageQuery extends PageQuery {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 环境 ID (为空则不过滤)
     */
    @Schema(description = "环境 ID (为空则不过滤)", example = "1")
    private Long envId;

    /**
     * 仅查询全局变量 (envId 为空)
     */
    @Schema(description = "仅查询全局变量 (envId 为空)", example = "false")
    private Boolean globalOnly;

    /**
     * 变量键 (模糊查询)
     */
    @Schema(description = "变量键 (模糊查询)", example = "user")
    private String varKey;
}
