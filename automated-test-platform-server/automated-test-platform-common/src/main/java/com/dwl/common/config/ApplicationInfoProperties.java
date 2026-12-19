package com.dwl.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 应用信息配置
 * <p>
 * 提供健康检查等场景使用的应用名称与版本号。
 *
 * @Author ByDWL
 */
@Data
@ConfigurationProperties(prefix = "application")
public class ApplicationInfoProperties {

    /**
     * 应用名称
     */
    private String name = "automated-test-platform-server";

    /**
     * 应用版本
     */
    private String version = "1.0.0-SNAPSHOT";
}
