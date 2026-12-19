package com.dwl.service.system.application.handler.user;

import com.dwl.common.ddd.DomainEventPublisher;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.aggregate.User;
import com.dwl.model.domain.system.event.UserPasswordResetEvent;
import com.dwl.model.domain.system.repository.UserRepository;
import com.dwl.service.system.application.command.user.ResetPasswordCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 重置密码命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成重置密码用例
 * 流程：加载聚合根 -> 新密码 BCrypt 加密 -> 调用聚合根 resetPassword() -> 仓储保存 -> 发布领域事件
 * 注意：业务规则在聚合根内，加密与编排由 Handler 负责，不写业务逻辑
 *
 * @Author ByDWL
 */
@Schema(description = """
        重置密码命令处理器
        
        应用层写操作处理器，负责编排领域对象完成重置密码用例
        流程：加载聚合根 -> 新密码 BCrypt 加密 -> 调用聚合根 resetPassword() -> 仓储保存 -> 发布领域事件
        注意：业务规则在聚合根内，加密与编排由 Handler 负责，不写业务逻辑
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class ResetPasswordCommandHandler {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final DomainEventPublisher eventPublisher;

    /**
     * 处理重置密码命令
     *
     * @param command 重置密码命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(ResetPasswordCommand command) {
        // 1. 加载聚合根
        User user = userRepository.findById(command.getUserId());
        if (Objects.isNull(user)) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }

        // 2. 新密码 BCrypt 加密后覆盖（明文不落库）
        user.resetPassword(passwordEncoder.encode(command.getNewPassword()));

        // 3. 仓储保存聚合根
        userRepository.save(user);
        log.info("用户密码已重置：id={}，username={}", user.getId(), user.getUsername());

        // 4. 发布领域事件（仅密码重置事件）
        user.pullDomainEventList(UserPasswordResetEvent.class).forEach(eventPublisher::publish);
    }
}
