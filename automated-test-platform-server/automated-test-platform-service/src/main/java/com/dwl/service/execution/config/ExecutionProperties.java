package com.dwl.service.execution.config;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Objects;

import static com.dwl.common.constant.common.ActionConstant.ARTIFACT_DOWNLOAD_URL;
import static com.dwl.common.constant.execution.ExecutionConstant.LEGACY_PUBLIC_NODE_TOKEN;
import static com.dwl.common.constant.mq.MqConstant.EXECUTION_COMMAND_TTL_MS;
import static com.dwl.common.constant.mq.MqConstant.EXECUTION_RESULT_TTL_MS;

/**
 * 执行管控配置
 * <p>
 * 统一维护节点心跳、补派发、结果重试、执行日志和产物存储参数。
 * 产物上传令牌不含默认值，缺失或沿用历史公开默认值时启动直接失败。
 *
 * @Author ByDWL
 */
@Data
@ConfigurationProperties(prefix = "atp.execution")
@Schema(description = """
        执行管控配置
        
        统一维护节点心跳、补派发、结果重试、执行日志和产物存储参数。产物上传令牌不含默认值，
        缺失或沿用历史公开默认值时启动直接失败
        """)
public class ExecutionProperties {

    /**
     * 无心跳判定离线的秒数
     */
    @Schema(description = "无心跳判定离线的秒数", example = "90")
    private long nodeOfflineSeconds = 90L;

    /**
     * 节点运行态缓存过期秒数
     */
    @Schema(description = "节点运行态缓存过期秒数", example = "90")
    private long nodeRuntimeTtlSeconds = 90L;

    /**
     * 选点时认可的心跳有效期秒数
     */
    @Schema(description = "选点时认可的心跳有效期秒数", example = "90")
    private long nodeHeartbeatTimeoutSeconds = 90L;

    /**
     * pending 执行记录纳入补派发的超时秒数
     */
    @Schema(description = "pending 执行记录纳入补派发的超时秒数", example = "60")
    private long redispatchPendingSeconds = 60L;

    /**
     * 单轮补派发扫描的任务数上限
     */
    @Schema(description = "单轮补派发扫描的任务数上限", example = "50")
    private int redispatchBatchSize = 50;

    /**
     * running 执行记录纳入超时回收的秒数
     * <p>
     * 必须大于执行指令与结果消息的最长存活时间，避免正常执行中的记录被误回收
     */
    @Schema(description = "running 执行记录纳入超时回收的秒数，必须大于执行指令与结果消息的最长存活时间",
            example = "1800")
    private long runningTimeoutSeconds = 1800L;

    /**
     * 单轮超时回收扫描的执行记录数上限
     */
    @Schema(description = "单轮超时回收扫描的执行记录数上限", example = "100")
    private int runningRecoveryBatchSize = 100;

    /**
     * 结果重试退避基础毫秒数
     */
    @Schema(description = "结果重试退避基础毫秒数", example = "30000")
    private long retryBackoffBaseMs = 30_000L;

    /**
     * 结果重试退避上限毫秒数
     */
    @Schema(description = "结果重试退避上限毫秒数", example = "600000")
    private long retryBackoffMaxMs = 600_000L;

    /**
     * 执行日志配置
     */
    @Schema(description = "执行日志配置")
    private Log log = new Log();

    /**
     * 执行产物配置
     */
    @Schema(description = "执行产物配置")
    private Artifact artifact = new Artifact();

    /**
     * 启动时校验产物上传令牌
     * <p>
     * 令牌缺失或沿用历史公开默认值都视为配置错误，直接让启动失败，
     * 避免开放写入入口以公开令牌运行。
     */
    @PostConstruct
    void validateArtifactNodeToken() {
        String nodeToken = Objects.isNull(artifact) ? null : artifact.getNodeToken();
        if (Objects.isNull(nodeToken) || nodeToken.isBlank()) {
            throw new IllegalStateException("执行节点上传令牌未配置，请注入环境变量 EXEC_NODE_TOKEN");
        }
        if (LEGACY_PUBLIC_NODE_TOKEN.equals(nodeToken)) {
            throw new IllegalStateException(
                    "执行节点上传令牌不得使用公开默认值 " + LEGACY_PUBLIC_NODE_TOKEN + "，请注入环境变量 EXEC_NODE_TOKEN");
        }
    }

    /**
     * 启动时校验超时回收阈值
     * <p>
     * 回收秒数与批量上限必须为正数；回收阈值换算为毫秒后必须大于执行指令与
     * 结果消息的队列存活时间，避免正常执行中的记录被误回收。
     * 硬超时与基础超时的大小关系由 {@link ExecutionConfigValidator} 统一校验
     */
    @PostConstruct
    void validateRecoveryThresholds() {
        if (runningTimeoutSeconds <= 0) {
            throw new IllegalStateException("running 执行记录回收阈值必须大于 0，当前值：" + runningTimeoutSeconds);
        }
        if (runningRecoveryBatchSize <= 0) {
            throw new IllegalStateException("单轮回收扫描批量上限必须大于 0，当前值：" + runningRecoveryBatchSize);
        }
        long runningTimeoutMs = runningTimeoutSeconds * 1000L;
        long queueTtlMs = Math.max(EXECUTION_COMMAND_TTL_MS, EXECUTION_RESULT_TTL_MS);
        if (runningTimeoutMs <= queueTtlMs) {
            throw new IllegalStateException(
                    "running 回收阈值（" + runningTimeoutSeconds + " 秒）必须大于执行消息最长队列存活时间 "
                            + queueTtlMs + " 毫秒，否则消息还在队列中的记录会被误回收");
        }
    }

    /**
     * 执行日志配置项
     *
     * @Author ByDWL
     */
    @Data
    @Schema(description = "执行日志配置项")
    public static class Log {

        /**
         * 日志保留天数
         */
        @Schema(description = "日志保留天数", example = "7")
        private long retentionDays = 7L;

        /**
         * 单个执行记录的日志最大条数
         */
        @Schema(description = "单个执行记录的日志最大条数", example = "5000")
        private long maxEntries = 5000L;
    }

    /**
     * 执行产物配置项
     *
     * @Author ByDWL
     */
    @Data
    @Schema(description = "执行产物配置项")
    public static class Artifact {

        /**
         * 本地产物存储根目录
         */
        @Schema(description = "本地产物存储根目录", example = "./data/execution-artifacts")
        private String root = "./data/execution-artifacts";

        /**
         * 产物公共访问前缀
         */
        @Schema(description = "产物公共访问前缀")
        private String publicBaseUrl = ARTIFACT_DOWNLOAD_URL;

        /**
         * 节点上传共享令牌，必须由环境变量 EXEC_NODE_TOKEN 注入
         */
        @Schema(description = "节点上传共享令牌，必须由环境变量 EXEC_NODE_TOKEN 注入")
        private String nodeToken;

        /**
         * 产物保留天数，小于等于 0 表示关闭清理
         */
        @Schema(description = "产物保留天数，小于等于 0 表示关闭清理", example = "30")
        private long retentionDays = 30L;
    }
}
