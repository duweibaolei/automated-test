package com.dwl.service.agent.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Agent 记忆配置装配
 *
 * @Author ByDWL
 */
@Configuration
@EnableConfigurationProperties(AgentMemoryProperties.class)
public class AgentMemoryConfiguration {
}
