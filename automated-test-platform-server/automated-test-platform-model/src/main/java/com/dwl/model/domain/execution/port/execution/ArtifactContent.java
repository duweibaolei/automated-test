package com.dwl.model.domain.execution.port.execution;


import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.nio.file.Path;

/**
 * 执行产物内容
 *
 * @param path        本地文件路径
 * @param contentType 内容类型
 * @Author ByDWL
 */
@Schema(description = "执行产物内容")
public record ArtifactContent(
        @Schema(description = "本地文件路径") Path path,
        @Schema(description = "内容类型") String contentType
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
