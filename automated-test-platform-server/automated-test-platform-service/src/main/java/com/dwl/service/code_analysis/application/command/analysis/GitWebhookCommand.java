package com.dwl.service.code_analysis.application.command.analysis;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * Git Webhook 接收命令
 * <p>
 * 承载路径中的仓库 ID、原始请求体与签名头
 * 原始请求体用于 HMAC 校验，校验通过后才解析为 DTO
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        Git Webhook 接收命令
        
        承载路径中的仓库 ID、原始请求体与签名头
        原始请求体用于 HMAC 校验，校验通过后才解析为 DTO
        """)
public class GitWebhookCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 仓库 ID
     */
    @Schema(description = "仓库 ID",
            example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long repoId;

    /**
     * 原始请求体
     */
    @Schema(description = "原始请求体")
    private String rawBody;

    /**
     * 签名值 (HmacSHA256 十六进制，可带 sha256= 前缀)
     */
    @Schema(description = "签名值 (HmacSHA256 十六进制，可带 sha256= 前缀)")
    private String signature;
}
