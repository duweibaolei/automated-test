package com.dwl.service.code_analysis.application.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * Git Webhook 请求体
 * <p>
 * 平台自有规范化格式，由 Git 服务端或 CI 侧按此结构推送
 * repoId 通过请求路径传入，不放在请求体中
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        Git Webhook 请求体
        
        平台自有规范化格式，由 Git 服务端或 CI 侧按此结构推送
        repoId 通过请求路径传入，不放在请求体中
        """)
public class GitWebhookDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 提交哈希（SHA-1）
     */
    @Schema(description = "提交哈希（SHA-1）",
            example = "a1b2c3d4e5f6",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String commitHash;

    /**
     * 分支名
     */
    @Schema(description = "分支名",
            example = "main",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String branch;

    /**
     * 提交者姓名
     */
    @Schema(description = "提交者姓名",
            example = "张三",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String authorName;

    /**
     * 提交者邮箱
     */
    @Schema(description = "提交者邮箱",
            example = "zhangsan@example.com")
    private String authorEmail;

    /**
     * 提交信息
     */
    @Schema(description = "提交信息",
            example = "feat: 新增用户管理接口",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String commitMessage;

    /**
     * 提交时间，支持 ISO-8601 或 yyyy-MM-dd HH:mm:ss，为空取当前时间
     */
    @Schema(description = "提交时间，支持 ISO-8601 或 yyyy-MM-dd HH:mm:ss，为空取当前时间",
            example = "2026-11-12 10:30:00")
    private String commitTime;

    /**
     * 新增行数
     */
    @Schema(description = "新增行数",
            example = "50")
    private Integer additions;

    /**
     * 删除行数
     */
    @Schema(description = "删除行数",
            example = "10")
    private Integer deletions;

    /**
     * 变更文件数
     */
    @Schema(description = "变更文件数",
            example = "5")
    private Integer changedFiles;
}
