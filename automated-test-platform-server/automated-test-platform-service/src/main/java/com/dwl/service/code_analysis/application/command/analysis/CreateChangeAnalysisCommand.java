package com.dwl.service.code_analysis.application.command.analysis;

import io.swagger.v3.oas.annotations.media.Schema;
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
 * 创建变更分析命令
 * <p>
 * repoId、branch、triggerSource 为必填项；提交范围与提交统计为选填，
 * 用于给启发式引擎提供分析上下文
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        创建变更分析命令
        
        repoId、branch、triggerSource 为必填项；提交范围与提交统计为选填，
        用于给启发式引擎提供分析上下文
        """)
public class CreateChangeAnalysisCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 仓库 ID
     */
    @NotNull(message = "仓库 ID 不能为空")
    @Schema(description = "仓库 ID",
            example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long repoId;

    /**
     * 分支名
     */
    @NotBlank(message = "分支名不能为空")
    @Schema(description = "分支名",
            example = "main",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String branch;

    /**
     * 起始 Commit Hash
     */
    @Schema(description = "起始 Commit Hash",
            example = "a1b2c3d4")
    private String startCommitHash;

    /**
     * 截止 Commit Hash
     */
    @Schema(description = "截止 Commit Hash",
            example = "e5f6a7b8")
    private String endCommitHash;

    /**
     * 触发来源：auto-Webhook自动 manual-手动
     */
    @NotBlank(message = "触发来源不能为空")
    @Schema(description = "触发来源：auto-Webhook自动 manual-手动",
            example = "manual",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String triggerSource;

    /**
     * 手动触发用户 ID
     */
    @Schema(description = "手动触发用户 ID",
            example = "1")
    private Long triggerUserId;

    /**
     * 关联提交记录 ID (Webhook 场景由提交记录回填)
     */
    @Schema(description = "关联提交记录 ID (Webhook 场景由提交记录回填)",
            example = "1")
    private Long commitId;

    /**
     * 提交信息 (选填，供启发式分析使用)
     */
    @Schema(description = "提交信息 (选填，供启发式分析使用)",
            example = "feat: 新增用户管理接口")
    private String commitMessage;

    /**
     * 手动补充变更说明 (选填，创建时写入)
     */
    @Size(max = 2000, message = "手动说明不能超过 2000 个字符")
    @Schema(description = "手动补充变更说明 (选填，创建时写入)",
            example = "本次变更涉及登录链路，需重点关注")
    private String manualDescription;

    /**
     * 变更文件数 (选填)
     */
    @Schema(description = "变更文件数 (选填)",
            example = "5")
    private Integer changedFiles;

    /**
     * 新增行数 (选填)
     */
    @Schema(description = "新增行数 (选填)",
            example = "120")
    private Integer additions;

    /**
     * 删除行数 (选填)
     */
    @Schema(description = "删除行数 (选填)",
            example = "30")
    private Integer deletions;
}
