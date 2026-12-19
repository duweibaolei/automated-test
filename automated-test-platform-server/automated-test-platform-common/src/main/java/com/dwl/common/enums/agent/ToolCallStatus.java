package com.dwl.common.enums.agent;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;

/**
 * 工具调用状态枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "工具调用状态枚举")
public enum ToolCallStatus implements CodedEnum {

    /**
     * 成功
     */
    SUCCESS("success", "成功"),

    /**
     * 失败
     */
    FAILED("failed", "失败"),

    /**
     * 超时
     */
    TIMEOUT("timeout", "超时");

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
     * @return ToolCallStatus 枚举，若未找到则为 null
     */
    public static ToolCallStatus fromCode(String code) {
        return CodedEnum.fromCode(ToolCallStatus.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(ToolCallStatus.class, code);
    }

    /**
     * 判断是否成功
     *
     * @param code 状态编码
     * @return 成功则为 true
     */
    public static boolean isSuccess(String code) {
        return Objects.nonNull(code) && SUCCESS.code.equals(code);
    }

    /**
     * 判断是否失败
     *
     * @param code 状态编码
     * @return 失败则为 true
     */
    public static boolean isFailed(String code) {
        return Objects.nonNull(code) && (FAILED.code.equals(code) || TIMEOUT.code.equals(code));
    }

}
