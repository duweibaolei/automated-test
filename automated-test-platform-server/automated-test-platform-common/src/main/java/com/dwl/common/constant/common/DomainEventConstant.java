package com.dwl.common.constant.common;

import io.swagger.v3.oas.annotations.media.Schema;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 领域事件常量
 * <p>
 * 统一维护消息头名称。
 *
 * @Author ByDWL
 */
@Schema(description = """
        领域事件常量
        
        统一维护消息头名称。
        """)
public final class DomainEventConstant {

    /**
     * 消息头：事件类型
     */
    public static final String HEADER_EVENT_TYPE = "eventType";
    /**
     * 消息头：事件唯一标识
     */
    public static final String HEADER_EVENT_ID = "eventId";

    /**
     * 消息头：死信重投次数，重投时累加，用于限制自动重投轮次
     */
    public static final String HEADER_REPLAY_COUNT = "replayCount";

    private DomainEventConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
