package com.dwl.web.config;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.result.R;
import com.dwl.security.cache.LoginTokenCache;
import com.dwl.security.jwt.JwtUtil;
import com.dwl.service.system.application.service.permission.UserPermissionQueryService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static com.dwl.common.constant.CommonConstant.HEALTH_PATH;
import static com.dwl.common.constant.common.ActionConstant.OPEN_ACTION_PATH;

/**
 * 安全配置
 * <p>
 * 提供密码编码器 Bean (BCrypt)，装配 JWT 认证过滤器与方法级鉴权
 * 白名单仅包含登录/刷新令牌/健康检查/接口文档，其余接口必须认证，
 * 具体操作权限由 Controller 方法上的 @PreAuthorize 校验；Actuator 仅健康检查匿名可读，
 * 指标等端点默认走认证（生产 profile 下进一步收口为只暴露 health）
 *
 * @Author ByDWL
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    /**
     * 无需认证的路径
     */
    private static final String[] WHITE_LIST = {
            // 开放动作：仅 @ApiAction(open=true) 的动作可匿名调用，由分发器再次校验
            OPEN_ACTION_PATH,
            HEALTH_PATH,
            // 仅健康检查匿名可读，指标等其余 Actuator 端点必须认证
            "/actuator/health",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/doc.html",
            "/error"
    };

    /**
     * 输出统一格式的 JSON 错误响应
     *
     * @param response     响应
     * @param httpStatus   HTTP 状态码
     * @param body         响应体
     * @param objectMapper JSON 序列化器
     * @throws IOException IO 异常
     */
    private static void writeJson(HttpServletResponse response, int httpStatus, R<Void> body,
                                  ObjectMapper objectMapper) throws IOException {
        response.setStatus(httpStatus);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }

    /**
     * 密码编码器 (BCrypt)
     *
     * @return 密码编码器 Bean
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 安全过滤器链
     * <p>
     * 无状态会话 + 白名单放行 + JWT 认证过滤器 + 统一的 401/403 JSON 响应
     *
     * @param http                       HttpSecurity
     * @param jwtUtil                    JWT 工具
     * @param loginTokenCache            登录令牌缓存
     * @param userPermissionQueryService 用户权限查询服务
     * @param objectMapper               JSON 序列化器
     * @return SecurityFilterChain
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtUtil jwtUtil,
                                                   LoginTokenCache loginTokenCache,
                                                   UserPermissionQueryService userPermissionQueryService,
                                                   ObjectMapper objectMapper) {
        JwtAuthenticationFilter jwtAuthenticationFilter =
                new JwtAuthenticationFilter(jwtUtil, loginTokenCache, userPermissionQueryService);

        http.csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(handler -> handler
                        .authenticationEntryPoint((request, response, ex) ->
                                writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                                        R.fail(ErrorCode.UNAUTHORIZED), objectMapper))
                        .accessDeniedHandler((request, response, ex) ->
                                writeJson(response, HttpServletResponse.SC_FORBIDDEN,
                                        R.fail(ErrorCode.FORBIDDEN), objectMapper)))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(WHITE_LIST).permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

}
