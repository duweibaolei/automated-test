package com.dwl.service.test_management.application.command.link;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 创建业务链路命令
 * <p>
 * 链路编号由后端生成，命令中不包含 linkNo
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        创建业务链路命令
        
        链路编号由后端生成，命令中不包含 linkNo
        """)
public class BusinessLinkCreateCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 链路名称
     */
    @NotBlank(message = "链路名称不能为空")
    @Schema(description = "链路名称",
            example = "用户注册到首次购买全流程",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String linkName;

    /**
     * 链路描述
     */
    @Schema(description = "链路描述")
    private String description;

    /**
     * 来源：auto/manual/hybrid (默认 manual)
     */
    @Schema(description = "来源：auto/manual/hybrid (默认 manual)",
            example = "manual")
    private String source;

    /**
     * 链路节点列表 (可选)
     */
    @Valid
    @Schema(description = "链路节点列表 (可选)")
    private List<CreateLinkNodeCommand> nodes;
}
