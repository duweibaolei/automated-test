package com.dwl.service.code_analysis.config;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Git 轮询配置
 * <p>
 * 本地演示环境无法接收 Git Webhook 时启用的轮询兜底配置。
 * 默认关闭，生产环境保持 Webhook 模式即可。
 *
 * @Author ByDWL
 */
@Data
@ConfigurationProperties(prefix = "atp.git-polling")
@Schema(description = """
        Git 轮询配置
        
        本地演示环境无法接收 Git Webhook 时启用的轮询兜底配置。默认关闭，生产环境保持 Webhook 模式即可
        """)
public class GitPollingProperties {

    /**
     * 是否启用轮询模式
     * <p>
     * 默认关闭；本地演示或内网无法接收 Webhook 时开启
     */
    @Schema(description = "是否启用轮询模式，默认关闭；本地演示或内网无法接收 Webhook 时开启")
    private boolean enabled = false;

    /**
     * 轮询间隔（毫秒）
     */
    @Schema(description = "轮询间隔（毫秒）", example = "60000")
    private long intervalMs = 60_000L;

    /**
     * JGit 临时仓库工作目录
     * <p>
     * 每个 Git 仓库会在该目录下创建独立的裸仓库做 fetch + log
     */
    @Schema(description = "JGit 临时仓库工作目录，每个 Git 仓库会在该目录下创建独立的裸仓库做 fetch + log",
            example = "./data/git-polling")
    private String workDir = "./data/git-polling";

    /**
     * 单轮扫描每个仓库最多处理的新提交数
     */
    @Schema(description = "单轮扫描每个仓库最多处理的新提交数", example = "50")
    private int maxCommitsPerRepo = 50;

    /**
     * fetch 超时时间（秒）
     */
    @Schema(description = "fetch 超时时间（秒）", example = "30")
    private int fetchTimeoutSeconds = 30;
}
