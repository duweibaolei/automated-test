package com.dwl.common.enums.execution;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 单步调试会话状态枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "单步调试会话状态枚举")
public enum DebugSessionStatus implements CodedEnum {

    /**
     * 已创建
     */
    CREATED("CREATED", "已创建"),

    /**
     * 运行中
     */
    RUNNING("RUNNING", "运行中"),

    /**
     * 已暂停
     */
    PAUSED("PAUSED", "已暂停"),

    /**
     * 已完成
     */
    COMPLETED("COMPLETED", "已完成"),

    /**
     * 已停止
     */
    STOPPED("STOPPED", "已停止"),

    /**
     * 已失败
     */
    FAILED("FAILED", "已失败"),

    /**
     * 已过期
     */
    EXPIRED("EXPIRED", "已过期");

    /**
     * 状态编码
     */
    private final String code;

    /**
     * 状态描述
     */
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 编码
     * @return DebugSessionStatus 枚举，若未找到则为 null
     */
    public static DebugSessionStatus fromCode(String code) {
        return CodedEnum.fromCode(DebugSessionStatus.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(DebugSessionStatus.class, code);
    }

}
