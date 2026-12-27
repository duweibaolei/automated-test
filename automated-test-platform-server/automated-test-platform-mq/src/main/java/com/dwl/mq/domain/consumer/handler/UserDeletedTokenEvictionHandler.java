package com.dwl.mq.domain.consumer.handler;

import com.dwl.model.domain.system.event.UserDeletedEvent;
import com.dwl.mq.domain.consumer.DomainEventDispatcher;
import com.dwl.security.cache.LoginTokenCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 用户删除令牌清退处理器
 * <p>
 * 消费用户删除事件，清退该用户的 Redis 登录令牌，
 * 避免已删除用户的 Token 在过期前继续可用
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserDeletedTokenEvictionHandler
        implements DomainEventDispatcher.DomainEventHandler<UserDeletedEvent> {

    /** 协作依赖：{@link LoginTokenCache} */
    private final LoginTokenCache loginTokenCache;

    /**
     * 处理用户删除事件 (清退登录令牌)
     *
     * @param event 用户删除事件
     */
    @Override
    public void handle(UserDeletedEvent event) {
        loginTokenCache.evict(event.getUserId());
        log.info("用户已删除，登录令牌已清除：userId={}，username={}",
                event.getUserId(), event.getUsername());
    }

    /**
     * 声明处理的事件类型
     *
     * @return 用户删除事件类型
     */
    @Override
    public Class<UserDeletedEvent> eventType() {
        return UserDeletedEvent.class;
    }
}
