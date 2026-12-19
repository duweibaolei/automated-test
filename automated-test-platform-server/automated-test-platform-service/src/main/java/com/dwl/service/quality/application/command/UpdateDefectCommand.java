package com.dwl.service.quality.application.command;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 编辑缺陷命令
 * <p>
 * 仅修改缺陷标题、严重等级与描述，不改变缺陷状态
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        编辑缺陷命令
        
        仅修改缺陷标题、严重等级与描述，不改变缺陷状态
        """)
public class UpdateDefectCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 缺陷 ID
     */
    @Schema(description = "缺陷 ID")
    private Long defectId;

    /**
     * 缺陷标题
     */
    @Schema(description = "缺陷标题")
    @NotBlank(message = "缺陷标题不能为空")
    @Size(max = 256, message = "缺陷标题长度不能超过 256")
    private String defectTitle;

    /**
     * 严重等级：critical/major/minor/trivial
     */
    @Schema(description = "严重等级：critical/major/minor/trivial")
    @NotBlank(message = "严重等级不能为空")
    private String severity;

    /**
     * 缺陷描述
     */
    @Schema(description = "缺陷描述")
    private String description;
}
