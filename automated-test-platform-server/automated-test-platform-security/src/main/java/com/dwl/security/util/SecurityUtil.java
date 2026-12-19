package com.dwl.security.util;


import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;
import static com.dwl.common.constant.system.SecurityConstant.ANONYMOUS_PRINCIPAL;

/**
 * 安全工具类
 * <p>
 * 从 Spring Security 上下文中获取当前登录用户信息的方法
 *
 * @Author ByDWL
 */
@Schema(description = """
        安全工具类
        
        从 Spring Security 上下文中获取当前登录用户信息的方法
        """)
public final class SecurityUtil {

    /**
     * 私有构造函数，防止实例化
     */
    private SecurityUtil() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 获取当前登录用户 ID
     * 从 Spring Security 上下文中提取已认证用户的 ID
     * 如果用户未认证或上下文中无信息，返回 null
     *
     * @return 当前登录用户 ID，未认证时返回 null
     */
    public static Long getCurrentUserId() {

        return Optional.ofNullable(getAuthentication()).map(Authentication::getPrincipal).filter(Long.class::isInstance)
                .map(Long.class::cast)
                .orElse(null);
    }

    /**
     * 获取当前登录用户 ID（字符串形式）
     * 从 Spring Security 上下文中提取已认证用户的 ID 字符串
     *
     * @return 当前登录用户 ID 字符串，未认证时返回 null
     */
    public static String getCurrentUserIdAsString() {
        Long userId = getCurrentUserId();
        return Optional.ofNullable(userId).map(String::valueOf).orElse(null);
    }

    /**
     * 获取当前登录用户名
     * 从 Spring Security 上下文中提取已认证用户的用户名
     * 如果用户未认证或上下文中无信息，返回 null
     *
     * @return 当前登录用户名，未认证时返回 null
     */
    public static String getCurrentUsername() {
        return Optional.ofNullable(getAuthentication())
                .map(Authentication::getName)
                .orElse(null);

    }

    /**
     * 判断当前用户是否已认证
     * 检查 Spring Security 上下文中是否存在已认证的 Authentication 对象
     *
     * @return 是否已认证
     */
    public static boolean isAuthenticated() {
        return Optional.ofNullable(getAuthentication())
                .filter(Authentication::isAuthenticated)
                .map(Authentication::getPrincipal)
                .filter(principal -> !ANONYMOUS_PRINCIPAL.equals(principal))
                .isPresent();
    }

    /**
     * 获取当前 Authentication 对象
     *
     * @return Authentication 对象，可能为 null
     */
    private static Authentication getAuthentication() {
        return Optional.of(SecurityContextHolder.getContext())
                .map(SecurityContext::getAuthentication)
                .orElse(null);
    }


}
