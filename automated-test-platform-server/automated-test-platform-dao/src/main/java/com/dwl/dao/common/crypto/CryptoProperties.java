package com.dwl.dao.common.crypto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 数据加密配置
 * <p>
 * 环境变量密钥通过原有 ATP_ENV_VAR_KEY 环境变量注入，不在代码中提供默认密钥。
 *
 * @Author ByDWL
 */
@Data
@ConfigurationProperties(prefix = "atp.crypto")
@Schema(description = """
        数据加密配置
        
        环境变量密钥通过原有 ATP_ENV_VAR_KEY 环境变量注入，不在代码中提供默认密钥。
        """)
public class CryptoProperties {

    /**
     * Base64 编码的环境变量加密密钥，为空时关闭加密
     */
    private String envVarKey = "";
}