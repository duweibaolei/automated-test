package com.dwl.service.test_management.application.command.tag;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 更新用例标签命令
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "更新用例标签命令")
public class CaseTagUpdateCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 标签名称
     */
    @NotBlank(message = "标签名称不能为空")
    @Schema(description = "标签名称",
            example = "冒烟测试",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String tagName;

    /**
     * 标签颜色
     */
    @Schema(description = "标签颜色",
            example = "#FF5722")
    private String tagColor;
}
