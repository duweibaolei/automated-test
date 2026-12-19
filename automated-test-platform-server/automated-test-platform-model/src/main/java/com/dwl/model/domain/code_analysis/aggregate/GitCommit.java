package com.dwl.model.domain.code_analysis.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.AggregateRoot;
import com.dwl.common.enums.SourceType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * Git 提交聚合根
 * <p>
 * 代码分析域的聚合根，表示一次 Git 提交记录
 * <p>
 * 包含：仓库 ID、提交哈希、分支、作者、提交信息、变更统计
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("git_commit")
@Schema(description = """
        Git 提交聚合根
        
        代码分析域的聚合根，表示一次 Git 提交记录
        
        包含：仓库 ID、提交哈希、分支、作者、提交信息、变更统计
        """)
public class GitCommit extends AggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 仓库 ID
     */
    @Schema(description = "所属仓库 ID",
            example = "1")
    private Long repoId;

    /**
     * 提交哈希（SHA-1）
     */
    @Schema(description = "提交哈希（SHA-1）",
            example = "a1b2c3d4e5f6")
    private String commitHash;

    /**
     * 分支名
     */
    @Schema(description = "分支名",
            example = "main")
    private String branch;

    /**
     * 提交者姓名
     */
    @Schema(description = "提交者姓名",
            example = "张三")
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
            example = "feat: 新增用户管理模块")
    private String commitMessage;

    /**
     * 提交时间
     */
    @Schema(description = "提交时间")
    private LocalDateTime commitTime;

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

    /**
     * 触发来源
     */
    @Schema(description = "触发来源",
            example = "auto",
            implementation = SourceType.class)
    private String triggerSource;

    /**
     * 更新时间
     */

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建 Git 提交记录
     *
     * @param repoId        仓库 ID
     * @param commitHash    提交哈希
     * @param branch        分支名
     * @param authorName    提交者姓名
     * @param authorEmail   提交者邮箱
     * @param commitMessage 提交信息
     * @param commitTime    提交时间
     * @param additions     新增行数
     * @param deletions     删除行数
     * @param changedFiles  变更文件数
     * @param triggerSource 触发来源
     * @return 新 Git 提交记录
     */
    public static GitCommit create(Long repoId, String commitHash, String branch,
                                   String authorName, String authorEmail, String commitMessage,
                                   LocalDateTime commitTime, Integer additions, Integer deletions,
                                   Integer changedFiles, String triggerSource) {
        return GitCommit.builder()
                .repoId(repoId)
                .commitHash(commitHash)
                .branch(branch)
                .authorName(authorName)
                .authorEmail(authorEmail)
                .commitMessage(commitMessage)
                .commitTime(commitTime)
                .additions(additions)
                .deletions(deletions)
                .changedFiles(changedFiles)
                .triggerSource(triggerSource)
                .build();
    }

}
