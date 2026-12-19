package com.dwl.service.code_analysis.config;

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
public class GitPollingProperties {

    /**
     * 是否启用轮询模式
     * <p>
     * 默认关闭；本地演示或内网无法接收 Webhook 时开启
     */
    private boolean enabled = false;

    /**
     * 轮询间隔（毫秒）
     */
    private long intervalMs = 60_000L;

    /**
     * JGit 临时仓库工作目录
     * <p>
     * 每个 Git 仓库会在该目录下创建独立的裸仓库做 fetch + log
     */
    private String workDir = "./data/git-polling";

    /**
     * 单轮扫描每个仓库最多处理的新提交数
     */
    private int maxCommitsPerRepo = 50;

    /**
     * fetch 超时时间（秒）
     */
    private int fetchTimeoutSeconds = 30;
}
