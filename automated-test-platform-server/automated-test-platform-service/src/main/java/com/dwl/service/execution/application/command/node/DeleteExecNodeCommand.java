package com.dwl.service.execution.application.command.node;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 删除执行节点命令
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "删除执行节点命令")
public class DeleteExecNodeCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 节点 ID，由路径参数回填
     */
    @Schema(description = "节点 ID，由路径参数回填",
            example = "1")
    private Long nodeId;
}
