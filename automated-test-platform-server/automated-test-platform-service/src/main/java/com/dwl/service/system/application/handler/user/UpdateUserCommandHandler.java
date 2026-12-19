package com.dwl.service.system.application.handler.user;

import com.dwl.common.ddd.DomainEventPublisher;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.aggregate.User;
import com.dwl.model.domain.system.event.UserProfileUpdatedEvent;
import com.dwl.model.domain.system.event.UserStatusChangedEvent;
import com.dwl.model.domain.system.repository.UserRepository;
import com.dwl.service.system.application.command.user.UpdateUserCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 更新用户命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成更新用户用例 (资料 + 状态)
 * 流程：加载聚合根 -> 调用聚合根 updateProfile()/enable()/disable() 部分更新 -> 仓储保存 -> 发布领域事件
 * 注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
 *
 * @Author ByDWL
 */
@Schema(description = """
        更新用户命令处理器
        
        应用层写操作处理器，负责编排领域对象完成更新用户用例 (资料 + 状态)
        流程：加载聚合根 -> 调用聚合根 updateProfile()/enable()/disable() 部分更新 -> 仓储保存 -> 发布领域事件
        注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class UpdateUserCommandHandler {

    private final UserRepository userRepository;
    private final DomainEventPublisher eventPublisher;

    /**
     * 处理更新用户命令
     *
     * @param command 更新用户命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UpdateUserCommand command) {
        // 1. 加载聚合根
        User user = userRepository.findById(command.getUserId());
        if (Objects.isNull(user)) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }

        // 2. 调用聚合根方法更新资料（业务规则：仅更新非空字段）
        user.updateProfile(command.get(User::getRealName), command.get(User::getEmail),
                command.get(User::getAvatar));

        // 3. 调用聚合根方法变更状态（规则与幂等由聚合根保证，仅状态变化时发布事件）
        user.changeStatus(command.get(User::getStatus));

        // 4. 仓储保存聚合根
        userRepository.save(user);
        log.info("用户已更新：id={}，username={}，status={}",
                user.getId(), user.getUsername(), user.getStatus());

        // 5. 发布领域事件（资料更新事件 + 状态变更事件，各自按需）
        user.pullDomainEventList(UserProfileUpdatedEvent.class).forEach(eventPublisher::publish);
        user.pullDomainEventList(UserStatusChangedEvent.class).forEach(eventPublisher::publish);
    }
}
