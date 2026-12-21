package com.dwl.web.config;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 开放动作入口限制配置
 * <p>
 * 仅约束 {@code /api/open-actions} 中以原始报文提交的请求；multipart 与 JSON 由
 * {@code spring.servlet.multipart} 与业务校验各自约束。
 *
 * @Author ByDWL
 */
@Data
@ConfigurationProperties(prefix = "atp.open-action")
@Schema(description = """
        开放动作入口限制配置
        
        仅约束 /api/open-actions 中以原始报文提交的请求；multipart 与 JSON 由
        spring.servlet.multipart 与业务校验各自约束
        """)
public class OpenActionLimitProperties {

    /**
     * 原始报文最大字节数，超出按 413 拒绝，默认 1MB
     */
    @Schema(description = "原始报文最大字节数，超出按 413 拒绝", example = "1048576")
    private long maxRawBodyBytes = 1048576L;
}
