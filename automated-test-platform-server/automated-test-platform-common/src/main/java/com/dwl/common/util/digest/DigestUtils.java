package com.dwl.common.util.digest;

import io.swagger.v3.oas.annotations.media.Schema;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * 通用摘要工具
 *
 * @Author ByDWL
 */
@Schema(description = "通用摘要工具")
public final class DigestUtils {

    private static final String SHA_256 = "SHA-256";

    private DigestUtils() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 计算 UTF-8 文本的 SHA-256 小写十六进制摘要
     *
     * @param text 原始文本
     * @return 64 位十六进制摘要，null 按空文本处理
     */
    public static String sha256Hex(String text) {
        try {
            byte[] content = Objects.isNull(text) ? new byte[0] : text.getBytes(StandardCharsets.UTF_8);
            MessageDigest digest = MessageDigest.getInstance(SHA_256);
            return HexFormat.of().formatHex(digest.digest(content));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 不可用", exception);
        }
    }
}
