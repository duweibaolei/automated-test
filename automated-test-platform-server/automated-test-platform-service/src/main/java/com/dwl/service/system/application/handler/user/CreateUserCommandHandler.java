package com.dwl.service.system.application.handler.user;

import com.dwl.common.ddd.DomainEventPublisher;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.aggregate.User;
import com.dwl.model.domain.system.event.UserCreatedEvent;
import com.dwl.model.domain.system.repository.UserRepository;
import com.dwl.service.system.application.command.user.CreateUserCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 创建用户命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成创建用户用例
 * 流程：用户名唯一性校验 -> 密码 BCrypt 加密 -> 调用聚合根工厂方法 -> 仓储保存 -> 发布领域事件
 * 注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
 *
 * @Author ByDWL
 */
@Schema(description = """
        创建用户命令处理器
        
        应用层写操作处理器，负责编排领域对象完成创建用户用例
        流程：用户名唯一性校验 -> 密码 BCrypt 加密 -> 调用聚合根工厂方法 -> 仓储保存 -> 发布领域事件
        注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class CreateUserCommandHandler {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final DomainEventPublisher eventPublisher;

    /**
     * 处理创建用户命令
     *
     * @param command 创建用户命令
     * @return 新用户 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handle(CreateUserCommand command) {
        // 1. 用户名唯一性校验
        if (userRepository.existsByUsername(command.get(User::getUsername))) {
            throw new BusinessException(ErrorCode.CONFLICT, "用户名已存在");
        }

        // 2. 密码 BCrypt 加密后创建（明文不落库，与登录链路的加密校验保持一致）
        User user = User.create(
                command.get(User::getUsername),
                passwordEncoder.encode(command.get(User::getPassword)),
                command.get(User::getRealName),
                command.get(User::getEmail),
                command.getRoleIds()
        );

        // 3. 仓储保存聚合根（含聚合内实体）
        user = userRepository.save(user);
        log.info("用户已创建：id={}，username={}", user.getId(), user.getUsername());

        // 4. 发布聚合根产生的领域事件（仅创建事件）
        user.pullDomainEventList(UserCreatedEvent.class).forEach(eventPublisher::publish);

        return user.getId();
    }
}
