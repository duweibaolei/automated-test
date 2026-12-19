package com.dwl.service.system.application.handler.user;

import com.dwl.common.ddd.DomainEventPublisher;
import com.dwl.common.enums.EnableStatus;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.system.aggregate.User;
import com.dwl.model.domain.system.event.UserLoginEvent;
import com.dwl.model.domain.system.repository.UserRepository;
import com.dwl.security.cache.LoginTokenCache;
import com.dwl.security.jwt.JwtUtil;
import com.dwl.service.system.application.command.user.LoginUserCommand;
import com.dwl.service.system.application.vo.auth.LoginVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

import static com.dwl.common.constant.system.SecurityConstant.BEARER_TOKEN_TYPE;

/**
 * 用户登录命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成用户登录用例
 * 流程：用户存在性校验 -> 状态校验 -> 聚合根 login() 校验密码并产生登录事件
 * -> 持久化最后登录时间 -> 生成 JWT(与 Redis TTL 同生命周期)并回填事件
 * -> 令牌写入 Redis 缓存（8 小时自动过期） -> 发布领域事件
 * 注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
 *
 * @Author ByDWL
 */
@Schema(description = """
        用户登录命令处理器
        
        应用层写操作处理器，负责编排领域对象完成用户登录用例
        流程：用户存在性校验 -> 状态校验 -> 聚合根 login() 校验密码并产生登录事件
        -> 持久化最后登录时间 -> 生成 JWT(与 Redis TTL 同生命周期)并回填事件
        -> 令牌写入 Redis 缓存（8 小时自动过期） -> 发布领域事件
        注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginUserCommandHandler {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final LoginTokenCache loginTokenCache;
    private final DomainEventPublisher eventPublisher;

    /**
     * 处理用户登录命令
     *
     * @param command 用户登录命令
     * @return 登录结果 VO
     */
    @Transactional(rollbackFor = Exception.class)
    public LoginVO handle(LoginUserCommand command) {
        // 1. 用户存在性校验
        User user = userRepository.findByUsername(command.getUsername())
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        // 2. 用户状态校验
        if (EnableStatus.isDisabled(user.getStatus())) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }

        /* 3. 聚合根校验密码并产生登录事件（业务规则封装在聚合根内）
         * login() 内部已消费该事件，此处直接复用返回的实例，避免二次拉取 */
        UserLoginEvent event = user.login(command.getPassword(), passwordEncoder::matches);

        // 4. 持久化最后登录时间
        userRepository.updateLastLoginTime(user.getId(), user.getLastLoginTime());

        // 5. 生成 JWT(与 Redis 缓存 TTL 同生命周期)并回填事件（令牌属基础设施关注点）
        long ttlSeconds = loginTokenCache.getTtlSeconds();
        event.setToken(jwtUtil.generateToken(user.getId(), user.getUsername(), ttlSeconds * 1000));
        event.setTokenType(BEARER_TOKEN_TYPE);
        event.setExpiresIn(ttlSeconds);

        // 6. 令牌写入 Redis 缓存（8 小时自动过期，后登录覆盖先登录）
        loginTokenCache.store(user.getId(), event.getToken());

        // 7. 发布聚合根产生的领域事件
        eventPublisher.publish(event);

        log.info("用户已登录：id={}，username={}", user.getId(), user.getUsername());

        return toVO(user, event);
    }

    /**
     * 组装登录响应 VO
     *
     * @param user  用户聚合根
     * @param event 用户登录事件（已回填令牌）
     * @return LoginVO
     */
    private LoginVO toVO(User user, UserLoginEvent event) {
        return BeanCopyUtils.copy(user, LoginVO.class, (source, target) -> {
            target.setToken(event.getToken());
            target.setTokenType(event.getTokenType());
            target.setExpiresIn(event.getExpiresIn());
            target.setUserId(Objects.toString(source.getId(), null));
            target.setNickname(source.getRealName());
        });
    }
}
