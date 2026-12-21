package com.dwl.mq.config;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 执行结果受理重试配置
 * <p>
 * 控制执行结果消费失败后的重试次数、退避间隔与失败记录：首投 1 次，最多再重试
 * {@code max-retries} 次，逐次按 {@code retry-delays-ms} 取退避时长，超出长度取最后一档；
 * 关闭开关即回到「失败直接死信」的原有行为，便于灰度
 *
 * @Author ByDWL
 */
@Data
@ConfigurationProperties(prefix = "atp.mq.execution-result")
@Schema(description = """
        执行结果受理重试配置
        
        控制执行结果消费失败后的重试次数、退避间隔与失败记录：首投 1 次，最多再重试 max-retries 次，逐次按 retry-delays-ms 取退避时长，超出长度取最后一档；关闭开关即回到「失败直接死信」的原有行为，便于灰度
        """)
public class ExecutionResultRetryProperties {

    /**
     * 重试总开关，关闭后受理失败直接进入死信
     */
    @Schema(description = "重试总开关，关闭后受理失败直接进入死信")
    private boolean retryEnabled = true;

    /**
     * 重试次数上限（不含首投）
     */
    @Schema(description = "重试次数上限（不含首投）")
    private int maxRetries = 3;

    /**
     * 各次重试的退避时长（毫秒），默认 10 秒、60 秒、300 秒
     */
    @Schema(description = "各次重试的退避时长（毫秒），默认 10 秒、60 秒、300 秒")
    private long[] retryDelaysMs = {10_000L, 60_000L, 300_000L};

    /**
     * 是否写入受理失败记录
     */
    @Schema(description = "是否写入受理失败记录")
    private boolean persistFailureRecord = true;

    /**
     * 解析指定重试次数的退避时长
     *
     * @param retryCount 第几次重试，从 1 开始
     * @return 退避时长（毫秒），超出配置长度时取最后一档
     */
    public long resolveDelayMs(int retryCount) {
        if (retryDelaysMs.length == 0) {
            return 0L;
        }
        int index = Math.max(0, Math.min(retryCount - 1, retryDelaysMs.length - 1));
        return retryDelaysMs[index];
    }

    /**
     * 判断本次投递后是否还能继续重试
     *
     * @param attempt 本次投递的序号，首投为 1
     * @return true 表示还有重试预算
     */
    public boolean retryable(int attempt) {
        return retryEnabled && attempt <= maxRetries;
    }
}
