package com.dwl.web.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

/**
 * 生产环境暴露面校验器
 * <p>
 * prod profile 下校验接口文档、Actuator 明细、指标端点与 MyBatis stdout 日志均已关闭，
 * 任一未关闭直接启动失败，避免生产匿名可读接口文档、健康明细与 SQL 参数
 *
 * @Author ByDWL
 */
@Component
@Profile("prod")
@RequiredArgsConstructor
public class ProdExposureValidator {

    /**
     * 生产环境不得暴露的 Actuator 端点
     */
    private static final List<String> FORBIDDEN_ACTUATOR_ENDPOINTS = List.of("metrics", "prometheus");

    /**
     * 环境配置，读取覆盖后的最终值
     */
    private final Environment environment;

    /**
     * 启动时校验生产暴露面
     */
    @PostConstruct
    void validateProductionExposure() {
        if (Boolean.TRUE.equals(environment.getProperty(
                "springdoc.api-docs.enabled", Boolean.class, Boolean.TRUE))) {
            throw new IllegalStateException("prod 环境必须关闭 springdoc.api-docs.enabled，避免匿名读取接口文档");
        }
        if (Boolean.TRUE.equals(environment.getProperty(
                "springdoc.swagger-ui.enabled", Boolean.class, Boolean.TRUE))) {
            throw new IllegalStateException("prod 环境必须关闭 springdoc.swagger-ui.enabled");
        }
        String exposure = environment.getProperty("management.endpoints.web.exposure.include", "");
        String normalizedExposure = exposure.toLowerCase(Locale.ROOT);
        for (String endpoint : FORBIDDEN_ACTUATOR_ENDPOINTS) {
            if (normalizedExposure.contains(endpoint)) {
                throw new IllegalStateException("prod 环境不得暴露 Actuator 端点 " + endpoint);
            }
        }
        String showDetails = environment.getProperty("management.endpoint.health.show-details", "never");
        if ("always".equalsIgnoreCase(showDetails)) {
            throw new IllegalStateException("prod 环境 management.endpoint.health.show-details 必须为 never");
        }
        String logImpl = environment.getProperty("mybatis-plus.configuration.log-impl", "");
        if (logImpl.toLowerCase(Locale.ROOT).contains("stdout")) {
            throw new IllegalStateException("prod 环境不得使用 StdOut SQL 日志");
        }
    }
}
