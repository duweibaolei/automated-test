package com.dwl.service.test_management.application.command.element;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 创建页面元素命令
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "创建页面元素命令")
public class PageElementCreateCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 元素编码 (唯一别名)
     */
    @NotBlank(message = "元素编码不能为空")
    @Schema(description = "元素编码 (唯一别名)",
            example = "btn_login",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String elementCode;

    /**
     * 元素名称
     */
    @NotBlank(message = "元素名称不能为空")
    @Schema(description = "元素名称",
            example = "登录按钮",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String elementName;

    /**
     * 所属页面
     */
    @Schema(description = "所属页面",
            example = "登录页")
    private String pageName;

    /**
     * 主定位类型：css/xpath/id/data-testid/name
     */
    @NotBlank(message = "主定位类型不能为空")
    @Schema(description = "主定位类型：css/xpath/id/data-testid/name",
            example = "css",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String locatorType;

    /**
     * 主定位值
     */
    @NotBlank(message = "主定位值不能为空")
    @Schema(description = "主定位值",
            example = "#login-btn",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String locatorValue;

    /**
     * 备份定位类型
     */
    @Schema(description = "备份定位类型",
            example = "xpath")
    private String backupLocatorType;

    /**
     * 备份定位值
     */
    @Schema(description = "备份定位值",
            example = "//button[@id='login-btn']")
    private String backupLocatorValue;

    /**
     * 描述
     */
    @Schema(description = "描述")
    private String description;

    /**
     * 来源：auto/manual/hybrid (默认 manual)
     */
    @Schema(description = "来源：auto/manual/hybrid (默认 manual)",
            example = "manual")
    private String source;
}
