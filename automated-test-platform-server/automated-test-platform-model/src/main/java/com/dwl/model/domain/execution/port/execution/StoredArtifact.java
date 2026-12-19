package com.dwl.model.domain.execution.port.execution;


import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;

/**
 * 已存储的执行产物
 *
 * @param storageKey 存储键（随机 UUID + 扩展名）
 * @param url        可访问地址
 * @Author ByDWL
 */
@Schema(description = "已存储的执行产物")
public record StoredArtifact(
        @Schema(description = "存储键") String storageKey,
        @Schema(description = "可访问地址") String url
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
