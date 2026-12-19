package com.dwl.common.enums.base;


import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Arrays;
import java.util.Objects;

/**
 * 枚举能力接口
 *
 * @Author ByDWL
 */
@Schema(description = "枚举能力接口")
public interface ValuedEnum {

    /**
     * 根据数值获取枚举
     *
     * @param enumType 枚举类型
     * @param value    数值编码
     * @param <E>      枚举类型
     * @return 枚举值，如果未找到则为 null
     */
    static <E extends Enum<E> & ValuedEnum> E of(Class<E> enumType, int value) {
        return Arrays.stream(enumType.getEnumConstants())
                .filter(e -> Objects.equals(e.getValue(), value))
                .findFirst().orElse(null);
    }

    /**
     * 数值编码
     *
     * @return 数值编码
     */
    @Schema(description = "数值编码",
            example = "1")
    Integer getValue();
}
