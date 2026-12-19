package com.dwl.service.execution.application.vo.artifact;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 执行产物地址视图对象
 *
 * @Author ByDWL
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "执行产物地址视图对象")
public class ArtifactUrlVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 产物可访问地址
     */
    @Schema(description = "产物可访问地址")
    private String url;
}
