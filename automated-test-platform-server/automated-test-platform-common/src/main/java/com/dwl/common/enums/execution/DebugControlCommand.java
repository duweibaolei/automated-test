package com.dwl.common.enums.execution;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 单步调试控制指令枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "单步调试控制指令枚举")
public enum DebugControlCommand implements CodedEnum {

    /**
     * 下一步
     */
    NEXT("NEXT", "下一步"),

    /**
     * 继续
     */
    CONTINUE("CONTINUE", "继续"),

    /**
     * 停止
     */
    STOP("STOP", "停止");

    /**
     * 指令编码
     */
    @Schema(description = "指令编码")
    private final String code;

    /**
     * 指令描述
     */
    @Schema(description = "指令描述")
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 编码
     * @return DebugControlCommand 枚举，若未找到则为 null
     */
    public static DebugControlCommand fromCode(String code) {
        return CodedEnum.fromCode(DebugControlCommand.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(DebugControlCommand.class, code);
    }

}
