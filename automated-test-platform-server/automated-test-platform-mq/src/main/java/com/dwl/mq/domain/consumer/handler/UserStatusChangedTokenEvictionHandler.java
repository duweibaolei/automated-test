package com.dwl.mq.domain.consumer.handler;

import com.dwl.model.domain.system.event.UserStatusChangedEvent;
import com.dwl.mq.domain.consumer.DomainEventDispatcher;
import com.dwl.security.cache.LoginTokenCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 用户状态变更令牌清退处理器
 * <p>
 * 消费用户状态变更事件，当用户被禁用时清退其 Redis 登录令牌，
 * 使已签发的 Token 立即失效 (配合登录令牌缓存的最新令牌校验)
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserStatusChangedTokenEvictionHandler
        implements DomainEventDispatcher.DomainEventHandler<UserStatusChangedEvent> {

    /** 协作依赖：{@link LoginTokenCache} */
    private final LoginTokenCache loginTokenCache;

    /**
     * 处理用户状态变更事件 (仅在禁用时清退令牌)
     *
     * @param event 用户状态变更事件
     */
    @Override
    public void handle(UserStatusChangedEvent event) {
        if (!event.isDisabling()) {
            log.debug("用户已启用，保留登录令牌：userId={}", event.getUserId());
            return;
        }
        loginTokenCache.evict(event.getUserId());
        log.info("用户已禁用，登录令牌已清除：userId={}", event.getUserId());
    }

    /**
     * 声明处理的事件类型
     *
     * @return 用户状态变更事件类型
     */
    @Override
    public Class<UserStatusChangedEvent> eventType() {
        return UserStatusChangedEvent.class;
    }
}
