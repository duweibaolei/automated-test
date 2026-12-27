package com.dwl.web.config;

import com.dwl.common.util.StringUtils;
import com.dwl.security.cache.LoginTokenCache;
import com.dwl.security.jwt.BearerTokenResolver;
import com.dwl.security.jwt.JwtUtil;
import com.dwl.service.system.application.service.permission.UserPermissionQueryService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.system.SecurityConstant.*;

/**
 * JWT 认证过滤器
 * <p>
 * 从 Authorization 头解析 Bearer 令牌，校验签名与 Redis 中的最新令牌，
 * 再按用户装载权限编码写入 SecurityContext，供方法级鉴权使用
 * <p>
 * 校验失败不直接返回错误，交由 Spring Security 的入口点决定 401/403，
 * 以免影响白名单接口 (登录/健康检查/接口文档)
 *
 * @Author ByDWL
 */
@Slf4j
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    /** 协作依赖：{@link JwtUtil} */
    private final JwtUtil jwtUtil;
    /** 协作依赖：{@link LoginTokenCache} */
    private final LoginTokenCache loginTokenCache;
    /** 协作依赖：{@link UserPermissionQueryService} */
    private final UserPermissionQueryService userPermissionQueryService;

    /**
     * 执行令牌解析与身份装载
     *
     * @param request     请求
     * @param response    响应
     * @param filterChain 过滤器链
     * @throws ServletException Servlet 异常
     * @throws IOException      IO 异常
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader(AUTHORIZATION_HEADER);
        if (StringUtils.isNotNull(header) && header.startsWith(BEARER_PREFIX)) {
            authenticate(BearerTokenResolver.resolve(header), request);
        }
        filterChain.doFilter(request, response);
    }

    /**
     * 校验令牌并写入认证上下文
     *
     * @param token   原始令牌
     * @param request 请求
     */
    private void authenticate(String token, HttpServletRequest request) {
        try {
            Claims claims = jwtUtil.parseToken(token);
            Long userId = claims.get(CLAIM_USER_ID, Long.class);

            // 令牌必须与 Redis 中该用户的最新令牌一致
            if (Objects.isNull(userId) || !loginTokenCache.validate(userId, token)) {
                log.debug("JWT 令牌已拒绝：userId={}", userId);
                return;
            }

            List<SimpleGrantedAuthority> authorities = userPermissionQueryService
                    .queryPermissionCodes(userId).stream()
                    .map(SimpleGrantedAuthority::new)
                    .toList();

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(userId, null, authorities);
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);

            log.debug("JWT 认证成功：userId={}，authorities={}", userId, authorities.size());
        } catch (JwtException | IllegalArgumentException e) {
            // 令牌无效或过期，保持匿名状态由入口点返回 401
            log.debug("JWT 解析失败：{}", e.getMessage());
            SecurityContextHolder.clearContext();
        }
    }
}
