package com.dwl.service.test_management.application.command.dataset;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 创建测试数据集命令
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "创建测试数据集命令")
public class TestDataSetCreateCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 数据集名称
     */
    @NotBlank(message = "数据集名称不能为空")
    @Schema(description = "数据集名称",
            example = "用户登录测试数据",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String setName;

    /**
     * 描述
     */
    @Schema(description = "描述")
    private String description;

    /**
     * 数据内容 (JSON 对象)
     */
    @NotBlank(message = "数据内容不能为空")
    @Schema(description = "数据内容 (JSON 对象)",
            example = "{\"username\":\"admin\",\"password\":\"123456\"}",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String dataJson;

    /**
     * 来源：auto/manual (默认 manual)
     */
    @Schema(description = "来源：auto/manual (默认 manual)",
            example = "manual")
    private String source;
}
