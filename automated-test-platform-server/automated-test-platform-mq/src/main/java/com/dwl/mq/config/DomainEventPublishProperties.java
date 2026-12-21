package com.dwl.mq.config;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 领域事件发布配置
 * <p>
 * 控制发布失败后的本地补发队列容量与死信重投策略；补发间隔通过
 * {@code atp.mq.domain-event.retry-interval-ms} 直接注入定时任务
 *
 * @Author ByDWL
 */
@Data
@ConfigurationProperties(prefix = "atp.mq.domain-event")
@Schema(description = """
        领域事件发布配置
        
        控制发布失败后的本地补发队列容量与死信重投策略；补发间隔通过
        atp.mq.domain-event.retry-interval-ms 直接注入定时任务
        """)
public class DomainEventPublishProperties {

    /**
     * 本地补发队列最大事件数，超出后新失败事件不再入队并记录错误
     */
    @Schema(description = "本地补发队列最大事件数，超出后新失败事件不再入队并记录错误")
    private int maxPending = 1000;

    /**
     * 死信重投配置
     */
    @Schema(description = "死信重投配置")
    private DeadLetter deadLetter = new DeadLetter();

    /**
     * 死信重投配置
     * <p>
     * 死信队列由平台统一监听并受控重投，避免「可重放」只停留在消息停在死信队列；
     * 重投安全依赖处理器级去重键，已成功的处理器不会因重投重复执行
     *
     * @Author ByDWL
     */
    @Data
    @Schema(description = """
            死信重投配置
            
            死信队列由平台统一监听并受控重投，避免「可重放」只停留在消息停在死信队列；
            重投安全依赖处理器级去重键，已成功的处理器不会因重投重复执行
            """)
    public static class DeadLetter {

        /**
         * 是否启用死信自动重投；关闭后死信仅保留队列内容等待人工处置
         */
        @Schema(description = "是否启用死信自动重投；关闭后死信仅保留队列内容等待人工处置")
        private boolean replayEnabled = true;

        /**
         * 单条事件最大自动重投次数，达到上限后放弃并记录错误日志
         */
        @Schema(description = "单条事件最大自动重投次数，达到上限后放弃并记录错误日志")
        private int maxReplay = 2;

        /**
         * 重投间隔基数（毫秒），实际间隔按重投次数线性递增
         */
        @Schema(description = "重投间隔基数（毫秒），实际间隔按重投次数线性递增")
        private long replayIntervalMs = 30000L;
    }
}
