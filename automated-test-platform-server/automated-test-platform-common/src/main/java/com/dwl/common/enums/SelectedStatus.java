package com.dwl.common.enums;

import com.dwl.common.enums.base.ValuedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;
import java.util.Optional;

/**
 * 选入状态枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "选入状态枚举")
public enum SelectedStatus implements ValuedEnum {

    /**
     * 已选入
     */
    SELECTED(1, "已选入"),

    /**
     * 未选入
     */
    NOT_SELECTED(0, "未选入");

    /**
     * 数值编码
     */
    private final Integer value;

    /**
     * 描述
     */
    private final String description;

    /**
     * 根据数值获取枚举
     *
     * @param value 数值编码
     * @return SelectedStatus 枚举，若未找到则为 null
     */
    public static SelectedStatus of(int value) {
        return ValuedEnum.of(SelectedStatus.class, value);
    }

    /**
     * 检查是否已选入
     *
     * @param value 数值编码
     * @return 已选入则为 true
     */
    public static boolean isSelected(Integer value) {
        return Optional.ofNullable(value).map(v -> Objects.equals(v, SELECTED.value)).orElse(false);
    }

    /**
     * 检查是否未选入
     *
     * @param value 数值编码
     * @return 未选入则为 true
     */
    public static boolean isNotSelected(Integer value) {
        return Optional.ofNullable(value).map(v -> Objects.equals(v, NOT_SELECTED.value)).orElse(false);
    }

}
