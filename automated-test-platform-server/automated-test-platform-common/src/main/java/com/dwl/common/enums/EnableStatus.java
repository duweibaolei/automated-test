package com.dwl.common.enums;

import com.dwl.common.enums.base.ValuedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;
import java.util.Optional;

/**
 * 启用状态枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "启用状态枚举")
public enum EnableStatus implements ValuedEnum {

    /**
     * 启用
     */
    ENABLED(1, "启用"),

    /**
     * 禁用
     */
    DISABLED(0, "禁用");

    /**
     * 数值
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
     * @return EnableStatus 枚举，若未找到则为 null
     */
    public static EnableStatus of(int value) {
        return ValuedEnum.of(EnableStatus.class, value);
    }

    /**
     * 检查是否启用
     *
     * @param value 数值编码
     * @return 启用则为真
     */
    public static boolean isEnabled(Integer value) {
        return Optional.ofNullable(value).
                map(v -> Objects.equals(v, ENABLED.value))
                .orElse(false);
    }

    /**
     * 检查是否已禁用
     *
     * @param value 数值编码
     * @return 禁用则为真
     */
    public static boolean isDisabled(Integer value) {
        return Optional.ofNullable(value).
                map(v -> Objects.equals(v, DISABLED.value)).orElse(false);
    }

    /**
     * 按目标状态执行启用或禁用动作，状态为空时不做任何处理；
     * 非 0/1 的非法状态值直接拒绝，不默认按禁用处理
     *
     * @param status     目标状态
     * @param onEnabled  启用动作
     * @param onDisabled 禁用动作
     * @throws IllegalArgumentException 当状态值不是 0 或 1 时抛出
     */
    public static void apply(Integer status, Runnable onEnabled, Runnable onDisabled) {
        // 空值不处理，非法值立即拒绝（of 查不到对应枚举时落入 default）
        switch (Objects.isNull(status) ? null : of(status)) {
            case null -> {
            }
            case ENABLED -> onEnabled.run();
            case DISABLED -> onDisabled.run();
            default -> throw new IllegalArgumentException("无效的启停状态：" + status);
        }
    }
}
