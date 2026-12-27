package com.dwl.service.system.application.vo.health;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 健康检查响应 VO
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = "健康检查响应 VO")
public class HealthVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 服务状态
     */
    @Schema(description = "服务状态", example = "UP")
    private String status;
    /**
     * 服务名称
     */
    @Schema(description = "服务名称", example = "automated-test-platform-server")
    private String service;
    /**
     * 应用版本号
     */
    @Schema(description = "应用版本号", example = "1.0.0-SNAPSHOT")
    private String version;
}
