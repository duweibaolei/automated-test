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
 * 录入缺陷命令
 * <p>
 * 录入一条状态为 open 的缺陷；关联执行记录、用例、提交与报告均为可选
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        录入缺陷命令
        
        录入一条状态为 open 的缺陷；关联执行记录、用例、提交与报告均为可选
        """)
public class CreateDefectCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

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

    /**
     * 关联执行记录 ID
     */
    @Schema(description = "关联执行记录 ID")
    private Long executionId;

    /**
     * 关联用例 ID
     */
    @Schema(description = "关联用例 ID")
    private Long caseId;

    /**
     * 关联提交 ID
     */
    @Schema(description = "关联提交 ID")
    private Long commitId;

    /**
     * 关联报告 ID
     */
    @Schema(description = "关联报告 ID")
    private Long reportId;
}
