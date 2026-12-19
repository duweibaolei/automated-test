package com.dwl.common.enums.execution;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 执行节点状态枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "执行节点状态枚举")
public enum ExecNodeStatus implements CodedEnum {

    /**
     * 健康
     */
    HEALTHY("healthy", "健康"),

    /**
     * 离线
     */
    OFFLINE("offline", "离线"),

    /**
     * 忙碌
     */
    BUSY("busy", "忙碌"),

    /**
     * 已停用
     */
    DISABLED("disabled", "已停用");

    /**
     * 状态编码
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
     * @return ExecNodeStatus 枚举，若未找到则为 null
     */
    public static ExecNodeStatus fromCode(String code) {
        return CodedEnum.fromCode(ExecNodeStatus.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(ExecNodeStatus.class, code);
    }

}
