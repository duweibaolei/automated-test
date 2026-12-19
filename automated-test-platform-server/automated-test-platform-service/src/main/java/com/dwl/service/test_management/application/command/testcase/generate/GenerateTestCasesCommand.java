package com.dwl.service.test_management.application.command.testcase.generate;

import com.dwl.service.test_management.application.dto.CaseScopeDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * AI 用例生成命令
 * <p>
 * 预览时只调用 AI 并返回草稿；确认时提交预览草稿落库，不重复调用 AI
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        AI 用例生成命令
        
        预览时只调用 AI 并返回草稿；确认时提交预览草稿落库，不重复调用 AI
        """)
public class GenerateTestCasesCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 页面 URL
     */
    @NotBlank(message = "页面 URL 不能为空")
    @Size(max = 1024, message = "页面 URL 长度不能超过 1024")
    @Schema(description = "页面 URL",
            example = "https://example.com/login",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String pageUrl;

    /**
     * 页面描述
     */
    @NotBlank(message = "页面描述不能为空")
    @Size(max = 2000, message = "页面描述长度不能超过 2000")
    @Schema(description = "页面描述",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String pageDescription;

    /**
     * 需求描述，可选
     */
    @Size(max = 2000, message = "需求描述长度不能超过 2000")
    @Schema(description = "需求描述，可选")
    private String requirement;

    /**
     * 用例归属模块
     */
    @NotBlank(message = "模块名称不能为空")
    @Size(max = 128, message = "模块名称长度不能超过 128")
    @Schema(description = "用例归属模块",
            example = "用户中心",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String moduleName;

    /**
     * 可选技术覆盖范围
     */
    @Valid
    @Size(max = 10, message = "覆盖范围不能超过 10 项")
    @Schema(description = "可选技术覆盖范围")
    private List<CaseScopeDTO> scopes;

    /**
     * 期望生成数量，默认 5，最大 10
     */
    @Min(value = 1, message = "生成数量至少为 1")
    @Max(value = 10, message = "生成数量不能超过 10")
    @Schema(description = "期望生成数量，默认 5，最大 10",
            example = "5")
    private Integer maxCases;

    /**
     * 是否仅预览不落库
     */
    @Schema(description = "是否仅预览不落库",
            example = "true")
    private Boolean preview;

    /**
     * AI 生成来源，确认落库时回传预览结果中的 source；只接受 llm/heuristic
     */
    @Size(max = 16, message = "生成来源长度不能超过 16")
    @Schema(description = "AI 生成来源，确认落库时回传预览结果中的 source；只接受 llm/heuristic",
            example = "llm")
    private String generationSource;

    /**
     * 确认落库的用例草稿，预览时无需传
     */
    @Valid
    @Size(max = 10, message = "待落库用例不能超过 10 条")
    @Schema(description = "确认落库的用例草稿，预览时无需传")
    private List<GeneratedTestCaseCommand> testCases;
}
