package com.dwl.common.constant.system;

import io.swagger.v3.oas.annotations.media.Schema;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 环境变量加密常量
 * <p>
 * 统一维护密文前缀、密钥配置名和 AES-GCM 算法参数。
 *
 * @Author ByDWL
 */
@Schema(description = """
        环境变量加密常量
        
        统一维护密文前缀、密钥配置名和 AES-GCM 算法参数。
        """)
public final class CryptoConstant {

    /**
     * v1 密文版本前缀
     */
    public static final String ENV_VAR_V1_PREFIX = "v1:";
    /**
     * 密钥对应的配置项名
     */
    public static final String ENV_VAR_KEY_CONFIG = "ATP_ENV_VAR_KEY";
    /**
     * GCM IV 长度（字节）
     */
    public static final int GCM_IV_LENGTH = 12;
    /**
     * GCM Tag 长度（位）
     */
    public static final int GCM_TAG_LENGTH_BITS = 128;
    /**
     * AES-GCM 加密转换名称
     */
    public static final String AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding";
    /**
     * AES 密钥算法名称
     */
    public static final String AES_KEY_ALGORITHM = "AES";
    /**
     * AES-128 密钥长度（字节）
     */
    public static final int AES_KEY_BYTES_128 = 16;
    /**
     * AES-192 密钥长度（字节）
     */
    public static final int AES_KEY_BYTES_192 = 24;
    /**
     * AES-256 密钥长度（字节）
     */
    public static final int AES_KEY_BYTES_256 = 32;

    private CryptoConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
