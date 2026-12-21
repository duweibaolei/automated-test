package com.dwl.service.execution.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.dwl.common.constant.execution.ExecutionConstant.LEGACY_PUBLIC_NODE_TOKEN;
import static org.junit.jupiter.api.Assertions.*;

/**
 * 执行管控配置校验测试
 * <p>
 * 覆盖产物上传令牌的启动校验：未配置、空白与历史公开默认值都必须让启动失败，
 * 仅在注入独立令牌时通过。
 *
 * @Author ByDWL
 */
class ExecutionPropertiesValidateTest {

    /**
     * 令牌缺失时启动失败
     */
    @Test
    @DisplayName("产物令牌缺失时启动失败")
    void failWhenTokenMissing() {
        ExecutionProperties properties = properties(null);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                properties::validateArtifactNodeToken);
        assertTrue(error.getMessage().contains("EXEC_NODE_TOKEN"));
    }

    /**
     * 令牌为空白时启动失败
     */
    @Test
    @DisplayName("产物令牌为空白时启动失败")
    void failWhenTokenBlank() {
        ExecutionProperties properties = properties("   ");

        assertThrows(IllegalStateException.class, properties::validateArtifactNodeToken);
    }

    /**
     * 沿用历史公开默认值时启动失败
     */
    @Test
    @DisplayName("产物令牌沿用公开默认值时启动失败")
    void failWhenTokenIsPublicDefault() {
        ExecutionProperties properties = properties(LEGACY_PUBLIC_NODE_TOKEN);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                properties::validateArtifactNodeToken);
        assertTrue(error.getMessage().contains("公开默认值"));
    }

    /**
     * 注入独立令牌时通过校验
     */
    @Test
    @DisplayName("注入独立令牌时校验通过")
    void passWhenTokenConfigured() {
        ExecutionProperties properties = properties("node-token-from-env");

        assertDoesNotThrow(properties::validateArtifactNodeToken);
        assertEquals("node-token-from-env", properties.getArtifact().getNodeToken());
    }

    /**
     * 回收阈值为 0 时启动失败
     */
    @Test
    @DisplayName("running 回收阈值为 0 时启动失败")
    void failWhenRunningTimeoutZero() {
        ExecutionProperties properties = properties("node-token-from-env");
        properties.setRunningTimeoutSeconds(0L);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                properties::validateRecoveryThresholds);
        assertTrue(error.getMessage().contains("回收阈值必须大于 0"));
    }

    /**
     * 回收扫描批量为负时启动失败
     */
    @Test
    @DisplayName("单轮回收批量上限为负时启动失败")
    void failWhenRecoveryBatchSizeNegative() {
        ExecutionProperties properties = properties("node-token-from-env");
        properties.setRunningRecoveryBatchSize(-1);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                properties::validateRecoveryThresholds);
        assertTrue(error.getMessage().contains("批量上限必须大于 0"));
    }

    /**
     * 回收阈值小于等于执行消息最长队列存活时间时启动失败
     */
    @Test
    @DisplayName("回收阈值小于等于队列 TTL 时启动失败")
    void failWhenRunningTimeoutNotGreaterThanQueueTtl() {
        ExecutionProperties properties = properties("node-token-from-env");
        properties.setRunningTimeoutSeconds(60L);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                properties::validateRecoveryThresholds);
        assertTrue(error.getMessage().contains("队列存活时间"));
    }

    /**
     * 默认阈值满足队列存活时间约束
     */
    @Test
    @DisplayName("默认回收阈值通过校验")
    void passWithDefaultThresholds() {
        ExecutionProperties properties = properties("node-token-from-env");

        assertDoesNotThrow(properties::validateRecoveryThresholds);
    }

    /**
     * 硬超时小于等于基础回收阈值时启动失败
     */
    @Test
    @DisplayName("硬超时小于等于 running 阈值时启动失败")
    void failWhenHardTimeoutNotGreaterThanRunning() {
        ExecutionProperties executionProperties = properties("node-token-from-env");
        executionProperties.setRunningTimeoutSeconds(7200L);
        ExecutionRecoveryProperties recoveryProperties = new ExecutionRecoveryProperties();
        recoveryProperties.setHardTimeoutSeconds(7200L);
        ExecutionConfigValidator validator =
                new ExecutionConfigValidator(executionProperties, recoveryProperties);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                validator::validateHardTimeoutGreaterThanRunning);
        assertTrue(error.getMessage().contains("必须大于 running 回收阈值"));
    }

    /**
     * 硬超时大于基础回收阈值时通过校验
     */
    @Test
    @DisplayName("硬超时大于 running 阈值时校验通过")
    void passWhenHardTimeoutGreaterThanRunning() {
        ExecutionProperties executionProperties = properties("node-token-from-env");
        ExecutionRecoveryProperties recoveryProperties = new ExecutionRecoveryProperties();
        recoveryProperties.setHardTimeoutSeconds(7200L);
        ExecutionConfigValidator validator =
                new ExecutionConfigValidator(executionProperties, recoveryProperties);

        assertDoesNotThrow(validator::validateHardTimeoutGreaterThanRunning);
    }

    /**
     * 组装带产物令牌的配置对象
     *
     * @param nodeToken 产物上传令牌
     * @return 配置对象
     */
    private ExecutionProperties properties(String nodeToken) {
        ExecutionProperties properties = new ExecutionProperties();
        ExecutionProperties.Artifact artifact = new ExecutionProperties.Artifact();
        artifact.setNodeToken(nodeToken);
        properties.setArtifact(artifact);
        return properties;
    }
}
