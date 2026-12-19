package com.dwl.web.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 生产环境暴露面校验测试
 * <p>
 * 覆盖合规配置与四类违规配置，确保生产误开接口文档、指标端点、健康明细或 SQL 日志时直接启动失败
 *
 * @Author ByDWL
 */
class ProdExposureValidatorTest {

    /**
     * 生产合规配置应通过校验
     */
    @Test
    @DisplayName("生产合规配置应通过校验")
    void shouldPassWhenProductionConfigIsSafe() {
        MockEnvironment environment = safeEnvironment();

        assertDoesNotThrow(() -> new ProdExposureValidator(environment).validateProductionExposure());
    }

    /**
     * 生产开启接口文档应启动失败
     */
    @Test
    @DisplayName("生产开启接口文档应启动失败")
    void shouldFailWhenApiDocsEnabled() {
        MockEnvironment environment = safeEnvironment().withProperty("springdoc.api-docs.enabled", "true");

        assertThrows(IllegalStateException.class,
                () -> new ProdExposureValidator(environment).validateProductionExposure());
    }

    /**
     * 生产暴露指标端点应启动失败
     */
    @Test
    @DisplayName("生产暴露指标端点应启动失败")
    void shouldFailWhenMetricsExposed() {
        MockEnvironment environment = safeEnvironment()
                .withProperty("management.endpoints.web.exposure.include", "health,prometheus");

        assertThrows(IllegalStateException.class,
                () -> new ProdExposureValidator(environment).validateProductionExposure());
    }

    /**
     * 生产回显健康明细应启动失败
     */
    @Test
    @DisplayName("生产回显健康明细应启动失败")
    void shouldFailWhenHealthDetailsAlways() {
        MockEnvironment environment = safeEnvironment()
                .withProperty("management.endpoint.health.show-details", "always");

        assertThrows(IllegalStateException.class,
                () -> new ProdExposureValidator(environment).validateProductionExposure());
    }

    /**
     * 生产打印 SQL 日志应启动失败
     */
    @Test
    @DisplayName("生产打印 SQL 日志应启动失败")
    void shouldFailWhenStdoutSqlLogEnabled() {
        MockEnvironment environment = safeEnvironment().withProperty(
                "mybatis-plus.configuration.log-impl", "org.apache.ibatis.logging.stdout.StdOutImpl");

        assertThrows(IllegalStateException.class,
                () -> new ProdExposureValidator(environment).validateProductionExposure());
    }

    /**
     * 构造生产合规配置
     *
     * @return 合规环境配置
     */
    private MockEnvironment safeEnvironment() {
        return new MockEnvironment()
                .withProperty("springdoc.api-docs.enabled", "false")
                .withProperty("springdoc.swagger-ui.enabled", "false")
                .withProperty("management.endpoints.web.exposure.include", "health")
                .withProperty("management.endpoint.health.show-details", "never")
                .withProperty("mybatis-plus.configuration.log-impl",
                        "org.apache.ibatis.logging.nologging.NoLoggingImpl");
    }
}
