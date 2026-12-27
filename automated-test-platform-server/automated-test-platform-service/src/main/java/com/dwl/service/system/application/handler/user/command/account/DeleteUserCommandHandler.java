package com.dwl.service.system.application.handler.user.command.account;

import com.dwl.common.ddd.DomainEventPublisher;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.aggregate.User;
import com.dwl.model.domain.system.event.UserDeletedEvent;
import com.dwl.model.domain.system.repository.UserRepository;
import com.dwl.service.system.application.command.user.DeleteUserCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 删除用户命令处理器
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeleteUserCommandHandler {

    /** 协作依赖：{@link UserRepository} */
    private final UserRepository userRepository;
    /** 协作依赖：{@link DomainEventPublisher} */
    private final DomainEventPublisher eventPublisher;

    /**
     * 处理删除用户命令（逻辑删除）
     *
     * @param command 删除用户命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(DeleteUserCommand command) {
        // 1. 加载聚合根
        User user = userRepository.findById(command.getUserId());
        if (Objects.isNull(user)) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }

        // 2. 调用聚合根方法逻辑删除
        user.delete();

        // 3. 仓储保存聚合根
        userRepository.save(user);
        log.info("用户已删除：id={}，username={}", user.getId(), user.getUsername());

        // 4. 发布领域事件（仅删除事件）
        user.pullDomainEventList(UserDeletedEvent.class).forEach(eventPublisher::publish);
    }
}
