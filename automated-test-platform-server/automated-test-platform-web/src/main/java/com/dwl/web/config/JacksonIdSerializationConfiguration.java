package com.dwl.web.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.module.SimpleModule;

/**
 * Jackson 业务主键序列化配置
 * <p>
 * 通过 {@link SimpleModule} 注册序列化修正器，Spring Boot 会自动把 Module Bean 装配到
 * 全局 ObjectMapper，因此所有对外响应体统一生效；入参反序列化不受影响，Jackson 默认
 * 已支持把字符串形式的数字回读为 Long
 *
 * @Author ByDWL
 */
@Configuration
public class JacksonIdSerializationConfiguration {

    /**
     * 业务主键字符串化模块
     *
     * @return Jackson 模块
     */
    @Bean
    public SimpleModule businessIdToStringModule() {
        SimpleModule module = new SimpleModule("business-id-to-string");
        module.setSerializerModifier(new BusinessIdToStringSerializerModifier());
        return module;
    }
}
