package com.dwl.dao.common.crypto;


import com.dwl.common.util.StringUtils;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Objects;

import static com.dwl.common.constant.system.CryptoConstant.*;

/**
 * 环境变量加解密器
 * <p>
 * 使用 AES-256-GCM 对敏感环境变量加密存储，密钥来自配置项 {@code ATP_ENV_VAR_KEY}。
 * 密文格式为 {@code v1:} 前缀 + Base64(12 字节 IV + 密文 + 16 字节 GCM Tag)，历史明文不带头，读取时原样返回。
 * 未配置密钥时退化为明文直通并告警。
 *
 * @Author ByDWL
 */
@Schema(description = """
        环境变量加解密器
        
        使用 AES-256-GCM 对敏感环境变量加密存储，密钥来自配置项 {@code ATP_ENV_VAR_KEY}。
        密文格式为 {@code v1:} 前缀 + Base64(12 字节 IV + 密文 + 16 字节 GCM Tag)，历史明文不带头，读取时原样返回。
        未配置密钥时退化为明文直通并告警。
        """)
@Slf4j
@Component
public class EnvVariableCipher {

    /**
     * AES 密钥，未配置时为 null
     */
    private final SecretKeySpec key;

    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * 构造函数
     *
     * @param cryptoProperties 数据加密配置
     */
    public EnvVariableCipher(CryptoProperties cryptoProperties) {
        this.key = parseKey(cryptoProperties.getEnvVarKey());
        // 未配置密钥时退化为明文直通并告警
        if (Objects.isNull(key)) {
            log.warn("{} 未配置，敏感环境变量将以明文保存。", ENV_VAR_KEY_CONFIG);
        } else {
            log.info("敏感环境变量加密已启用，密文版本：{}", ENV_VAR_V1_PREFIX);
        }
    }

    /**
     * 判断存储值是否为本类加密产物
     *
     * @param value 存储值，明文或密文
     * @return 如果是 v1 密文返回 true
     */
    public boolean isEncrypted(String value) {
        return Objects.nonNull(value) && value.startsWith(ENV_VAR_V1_PREFIX);
    }

    /**
     * 加密变量值
     *
     * @param plaintext 明文
     * @return 密文；密钥缺失或入参为空时原样返回
     */
    public String encrypt(String plaintext) {
        // 空值或未配置密钥时退化为明文直通
        if (StringUtils.isNullOrEmpty(plaintext) || Objects.isNull(key)) {
            return plaintext;
        }
        try {
            byte[] iv = new byte[GCM_IV_LENGTH];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            byte[] payload = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, payload, 0, iv.length);
            System.arraycopy(encrypted, 0, payload, iv.length, encrypted.length);
            return ENV_VAR_V1_PREFIX + Base64.getEncoder().encodeToString(payload);
        } catch (Exception e) {
            // 加密失败说明密钥或 JCE 环境异常，直接失败而不是明文落库
            throw new IllegalStateException("环境变量加密失败", e);
        }
    }

    /**
     * 解密变量值
     *
     * @param stored 存储值，明文或密文
     * @return 明文；非密文原样返回；密钥缺失或解密失败时告警并原样返回
     */
    public String decrypt(String stored) {
        // 明文（无 v1 版本前缀）原样返回
        if (!isEncrypted(stored)) {
            return stored;
        }
        if (Objects.isNull(key)) {
            log.warn("检测到 {} 密文环境变量但密钥未配置，原样返回。", ENV_VAR_V1_PREFIX);
            return stored;
        }
        try {
            byte[] payload = Base64.getDecoder().decode(stored.substring(ENV_VAR_V1_PREFIX.length()));
            if (payload.length <= GCM_IV_LENGTH) {
                return stored;
            }
            byte[] iv = new byte[GCM_IV_LENGTH];
            System.arraycopy(payload, 0, iv, 0, GCM_IV_LENGTH);
            Cipher cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] decrypted = cipher.doFinal(payload, GCM_IV_LENGTH, payload.length - GCM_IV_LENGTH);
            return new String(decrypted, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.warn("环境变量解密失败，原样返回。", e);
            return stored;
        }
    }

    /**
     * 解析 Base64 密钥
     *
     * @param base64Key Base64 密钥
     * @return AES 密钥；未配置或非法时返回 null
     */
    private SecretKeySpec parseKey(String base64Key) {
        if (StringUtils.isNullOrEmpty(base64Key)) {
            return null;
        }
        try {
            byte[] keyBytes = Base64.getDecoder().decode(base64Key.trim());
            if (keyBytes.length != AES_KEY_BYTES_128
                    && keyBytes.length != AES_KEY_BYTES_192
                    && keyBytes.length != AES_KEY_BYTES_256) {
                log.warn("{} 解码后长度 {} 字节非法，需 16、24、32 字节，已忽略。",
                        ENV_VAR_KEY_CONFIG, keyBytes.length);
                return null;
            }
            return new SecretKeySpec(keyBytes, AES_KEY_ALGORITHM);
        } catch (IllegalArgumentException e) {
            log.warn("{} 不是合法 Base64，已忽略。", ENV_VAR_KEY_CONFIG);
            return null;
        }
    }
}
