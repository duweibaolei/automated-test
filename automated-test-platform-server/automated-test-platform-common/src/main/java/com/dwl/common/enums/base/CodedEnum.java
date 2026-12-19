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
public interface CodedEnum {

    /**
     * 根据编码获取枚举
     *
     * @param enumType 枚举类型
     * @param code     编码
     * @param <E>      枚举类型
     * @return 枚举值，如果未找到则为 null
     */
    static <E extends Enum<E> & CodedEnum> E fromCode(Class<E> enumType, String code) {
        return Arrays.stream(enumType.getEnumConstants())
                .filter(e -> Objects.equals(e.getCode(), code))
                .findFirst().orElse(null);
    }

    /**
     * 检查编码是否存在
     *
     * @param enumType 枚举类型
     * @param code     编码
     * @param <E>      枚举类型
     * @return 是否存在
     */
    static <E extends Enum<E> & CodedEnum> boolean exists(Class<E> enumType, String code) {
        return Objects.nonNull(fromCode(enumType, code));
    }

    /**
     * 枚举编码
     *
     * @return 编码
     */
    @Schema(description = "枚举编码",
            example = "staging")
    String getCode();
}
