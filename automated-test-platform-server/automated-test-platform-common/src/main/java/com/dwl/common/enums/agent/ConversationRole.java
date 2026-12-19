package com.dwl.common.enums.agent;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 对话角色枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "对话角色枚举")
public enum ConversationRole implements CodedEnum {

    /**
     * 用户
     */
    USER("user", "用户"),

    /**
     * Agent 执行角色
     */
    AGENT("agent", "Agent"),

    /**
     * 编排
     */
    MASTER("master", "编排"),

    /**
     * 系统
     */
    SYSTEM("system", "系统");

    /**
     * 角色编码
     */
    private final String code;

    /**
     * 描述
     */
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 编码
     * @return ConversationRole 枚举，若未找到则为 null
     */
    public static ConversationRole fromCode(String code) {
        return CodedEnum.fromCode(ConversationRole.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(ConversationRole.class, code);
    }

}
