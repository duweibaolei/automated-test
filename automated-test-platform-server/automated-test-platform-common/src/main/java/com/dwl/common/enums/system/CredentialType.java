package com.dwl.common.enums.system;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 凭据类型枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "凭据类型枚举")
public enum CredentialType implements CodedEnum {

    /**
     * 访问令牌
     */
    ACCESS_TOKEN("access_token", "访问令牌"),

    /**
     * 用户名密码
     */
    USERNAME_PASSWORD("username_password", "用户名密码"),

    /**
     * SSH 私钥
     */
    SSH_KEY("ssh_key", "SSH 私钥"),

    /**
     * 签名密钥对
     */
    SIGNATURE_KEY("signature_key", "签名密钥对"),

    /**
     * 证书
     */
    CERTIFICATE("certificate", "证书"),

    /**
     * OAuth2 客户端凭据
     */
    OAUTH2_CLIENT("oauth2_client", "OAuth2 客户端凭据");

    /**
     * 类型编码
     */
    private final String code;

    /**
     * 描述
     */
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 编码
     * @return CredentialType 枚举，若未找到则为 null
     */
    public static CredentialType fromCode(String code) {
        return CodedEnum.fromCode(CredentialType.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(CredentialType.class, code);
    }

}
