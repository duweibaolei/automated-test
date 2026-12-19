package com.dwl.service.execution.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 执行记录超时回收配置
 * <p>
 * 心跳与在飞信号只能证明节点繁忙、无法证明具体执行记录仍在运行，因此为繁忙节点的
 * 执行记录增加更长的硬超时上限，避免长任务被基础超时误回收
 *
 * @Author ByDWL
 */
@Data
@ConfigurationProperties(prefix = "atp.execution.recovery")
public class ExecutionRecoveryProperties {

    /**
     * 节点仍有在飞任务时的硬超时秒数，必须大于基础超时
     */
    private long hardTimeoutSeconds = 7200L;
}
