package com.dwl.service.execution.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 执行管控配置协调校验器
 * <p>
 * 校验跨越多个配置类的关系约束：硬超时必须大于基础回收阈值，
 * 否则「节点繁忙延长保留」的语义与基础超时矛盾，启动直接失败
 *
 * @Author ByDWL
 */
@Component
@RequiredArgsConstructor
public class ExecutionConfigValidator {

    /** 协作依赖：{@link ExecutionProperties} */
    private final ExecutionProperties executionProperties;
    /** 协作依赖：{@link ExecutionRecoveryProperties} */
    private final ExecutionRecoveryProperties recoveryProperties;

    /**
     * 启动时校验硬超时与基础回收阈值的大小关系
     */
    @PostConstruct
    void validateHardTimeoutGreaterThanRunning() {
        long runningTimeoutSeconds = executionProperties.getRunningTimeoutSeconds();
        long hardTimeoutSeconds = recoveryProperties.getHardTimeoutSeconds();
        if (hardTimeoutSeconds <= runningTimeoutSeconds) {
            throw new IllegalStateException(
                    "硬超时（" + hardTimeoutSeconds + " 秒）必须大于 running 回收阈值（"
                            + runningTimeoutSeconds + " 秒），两者相等或倒置会让节点繁忙延长保留的语义失效");
        }
    }
}
