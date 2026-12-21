package com.dwl.common.constant.system;

import java.util.List;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;
import static com.dwl.common.constant.CommonConstant.HEALTH_PATH;
import static com.dwl.common.constant.common.ActionConstant.OPEN_ACTION_PATH;

/**
 * 安全模块常量
 * <p>
 * 统一维护 JWT、Bearer 令牌、安全上下文、匿名放行路径与生产环境禁用端点相关固定值。
 *
 * @Author ByDWL
 */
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
    /**
     * Actuator 健康检查路径
     */
    public static final String ACTUATOR_HEALTH_PATH = "/actuator/health";
    /**
     * 无需认证的路径
     */
    public static final String[] PERMIT_ALL_PATHS = {
            // 开放动作：仅 @ApiAction(open=true) 的动作可匿名调用，由分发器再次校验
            OPEN_ACTION_PATH,
            HEALTH_PATH,
            // 仅健康检查匿名可读，指标等其余 Actuator 端点必须认证
            ACTUATOR_HEALTH_PATH,
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/doc.html",
            "/error"
    };
    /**
     * 生产环境不得暴露的 Actuator 端点
     */
    public static final List<String> PROD_FORBIDDEN_ACTUATOR_ENDPOINTS = List.of("metrics", "prometheus");

    private SecurityConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}