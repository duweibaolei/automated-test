package com.dwl.common.constant.system;

import io.swagger.v3.oas.annotations.media.Schema;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 安全模块常量
 * <p>
 * 统一维护 JWT、Bearer 令牌和安全上下文相关固定值。
 *
 * @Author ByDWL
 */
@Schema(description = """
        安全模块常量
        
        统一维护 JWT、Bearer 令牌和安全上下文相关固定值。
        """)
public final class SecurityConstant {

    /**
     * JWT 中用户 ID 的 claim 名称
     */
    public static final String CLAIM_USER_ID = "userId";
    /**
     * HMAC-SHA256 签名密钥最小长度（字节）
     */
    public static final int JWT_MIN_SECRET_BYTES = 32;
    /**
     * Authorization 请求头中的 Bearer 前缀
     */
    public static final String BEARER_PREFIX = "Bearer ";
    /**
     * 令牌响应中的令牌类型
     */
    public static final String BEARER_TOKEN_TYPE = "Bearer";
    /**
     * Spring Security 匿名用户主体标识
     */
    public static final String ANONYMOUS_PRINCIPAL = "anonymousUser";
    /**
     * 登录令牌默认有效期（小时）
     */
    public static final long DEFAULT_LOGIN_TOKEN_TTL_HOURS = 8L;
    /**
     * JWT 默认有效期（小时）
     */
    public static final long DEFAULT_JWT_TTL_HOURS = 24L;
    /**
     * Authorization 认证请求头名称
     */
    public static final String AUTHORIZATION_HEADER = "Authorization";
    /**
     * 转发来源 IP 请求头名称
     */
    public static final String FORWARDED_FOR_HEADER = "X-Forwarded-For";
    /**
     * 执行节点共享令牌请求头名称
     */
    public static final String EXEC_NODE_TOKEN_HEADER = "X-Exec-Node-Token";

    private SecurityConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
