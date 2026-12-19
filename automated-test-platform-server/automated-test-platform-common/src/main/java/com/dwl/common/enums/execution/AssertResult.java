package com.dwl.common.enums.execution;

import com.dwl.common.enums.base.ValuedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 断言结果枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "断言结果枚举")
public enum AssertResult implements ValuedEnum {

    /**
     * 通过
     */
    PASSED(1, "通过"),
    /**
     * 失败
     */
    FAILED(0, "失败"),
    /**
     * 不适用
     */
    NOT_APPLICABLE(-1, "不适用");
    /**
     * 结果值
     */
    private final Integer value;

    /**
     * 中文描述
     */
    private final String description;


    /**
     * 根据数值获取枚举
     *
     * @param value 数值编码
     * @return AssertResult 枚举，若未找到则为 null
     */
    public static AssertResult of(int value) {
        return ValuedEnum.of(AssertResult.class, value);
    }

}
