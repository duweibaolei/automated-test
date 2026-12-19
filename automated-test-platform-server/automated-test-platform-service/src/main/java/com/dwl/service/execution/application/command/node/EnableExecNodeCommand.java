package com.dwl.service.execution.application.command.node;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 启用执行节点命令
 * <p>
 * 仅停用状态的节点恢复为 healthy，其余状态保持不变
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        启用执行节点命令
        
        仅停用状态的节点恢复为 healthy，其余状态保持不变
        """)
public class EnableExecNodeCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 节点 ID
     */
    @Schema(description = "节点 ID",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeId;
}
