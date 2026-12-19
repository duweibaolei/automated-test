package com.dwl.service.execution.application.command.node.config;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 更新执行节点命令
 * <p>
 * 只更新节点基本信息，不改变状态与心跳；节点名称与其他节点重复时拒绝
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        更新执行节点命令
        
        只更新节点基本信息，不改变状态与心跳；节点名称与其他节点重复时拒绝
        """)
public class UpdateExecNodeCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 节点 ID，由路径参数回填
     */
    @Schema(description = "节点 ID，由路径参数回填",
            example = "1")
    private Long nodeId;

    /**
     * 节点名称
     */
    @NotBlank(message = "节点名称不能为空")
    @Size(max = 64, message = "节点名称长度不能超过 64")
    @Schema(description = "节点名称",
            example = "node-01",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String nodeName;

    /**
     * 节点地址
     */
    @NotBlank(message = "节点地址不能为空")
    @Size(max = 256, message = "节点地址长度不能超过 256")
    @Schema(description = "节点地址",
            example = "192.168.1.100",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String nodeHost;

    /**
     * 节点端口
     */
    @NotNull(message = "节点端口不能为空")
    @Min(value = 1, message = "节点端口必须大于 0")
    @Schema(description = "节点端口",
            example = "4444",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer nodePort;

    /**
     * 支持浏览器类型，逗号分隔 (默认 chromium)
     */
    @Schema(description = "支持浏览器类型，逗号分隔 (默认 chromium)",
            example = "chromium,firefox")
    private String browserTypes;

    /**
     * 最大并发数，为空表示不修改
     */
    @Schema(description = "最大并发数，为空表示不修改",
            example = "2")
    private Integer maxConcurrent;
}
