package com.dwl;

import io.github.cdimascio.dotenv.Dotenv;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.mybatis.spring.annotation.MapperScan;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 自动化测试平台服务端启动类
 *
 * @Author ByDWL
 */
@SpringBootApplication
@EnableScheduling
@ConfigurationPropertiesScan
@MapperScan("com.dwl.dao.*.mapper")
@OpenAPIDefinition(info = @Info(
        title = "Automated Test Platform Server API",
        version = "1.0.0",
        description = "自动化测试平台服务端启动类"
))
public class AutomatedTestPlatformApplication {

    /**
     * 启动类日志记录器
     */
    private static final Logger log = LoggerFactory.getLogger(AutomatedTestPlatformApplication.class);

    /**
     * 服务启动入口
     *
     * @param args 启动参数
     */
    public static void main(String[] args) {
        loadDotenvIfExists();
        SpringApplication.run(AutomatedTestPlatformApplication.class, args);
    }

    /**
     * 尝试加载 .env 文件到系统属性
     */
    private static void loadDotenvIfExists() {
        String[] candidates = {
                "automated-test-platform-server" + File.separator + "automated-test-platform-admin"
                        + File.separator + "src",
                "automated-test-platform-server" + File.separator + "automated-test-platform-admin",
                "automated-test-platform-server",
                ".",
        };
        for (String dir : candidates) {
            Path envPath = Path.of(dir, ".env");
            if (!Files.exists(envPath)) {
                continue;
            }
            try {
                Dotenv dotenv = Dotenv.configure()
                        .directory(dir)
                        .filename(".env")
                        .load();
                int count = 0;
                for (var entry : dotenv.entries()) {
                    System.setProperty(entry.getKey(), entry.getValue());
                    count++;
                }
                if (count > 0) {
                    log.info("已加载 {} 个 .env 键值到系统属性，来源：{}", count, envPath.toAbsolutePath());
                }
                return;
            } catch (Exception e) {
                log.warn("加载 .env 文件失败：{}", envPath.toAbsolutePath(), e);
            }
        }
    }
}