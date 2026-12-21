package com.dwl.service.code_analysis.application.webhook;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.GIT_WEBHOOK_HMAC_SHA256;
import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.GIT_WEBHOOK_SIGNATURE_PREFIX;

/**
 * Webhook 签名校验器
 * <p>
 * 只负责 HMAC-SHA256 签名计算与常量时间比较，不参与解析、编排与持久化
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@Schema(description = """
        Webhook 签名校验器
        
        只负责 HMAC-SHA256 签名计算与常量时间比较，不参与解析、编排与持久化
        """)
public class WebhookSignatureVerifier {

    /**
     * 校验 HMAC-SHA256 签名
     *
     * @param rawBody   原始请求体
     * @param secret    签名密钥
     * @param signature 请求头签名
     * @return 校验通过返回 true
     */
    public boolean verify(String rawBody, String secret, String signature) {
        if (!StringUtils.isNotNull(rawBody) || !StringUtils.isNotNull(signature)) {
            return false;
        }
        String normalized = signature.trim().toLowerCase();
        if (normalized.startsWith(GIT_WEBHOOK_SIGNATURE_PREFIX)) {
            normalized = normalized.substring(GIT_WEBHOOK_SIGNATURE_PREFIX.length());
        }
        String expected = hmacSha256Hex(rawBody, secret);
        // 常量时间比较，避免时序侧信道
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                normalized.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 计算 HMAC-SHA256 十六进制摘要
     *
     * @param rawBody 原始请求体
     * @param secret  签名密钥
     * @return 十六进制摘要
     */
    private String hmacSha256Hex(String rawBody, String secret) {
        try {
            Mac mac = Mac.getInstance(GIT_WEBHOOK_HMAC_SHA256);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), GIT_WEBHOOK_HMAC_SHA256));
            byte[] digest = mac.doFinal(rawBody.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(digest.length * 2);
            for (byte value : digest) {
                builder.append(String.format("%02x", value));
            }
            return builder.toString();
        } catch (GeneralSecurityException ex) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Webhook 签名计算失败", ex);
        }
    }
}
